package com.ruoyi.projects.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;

@Service
public class ExternalSignageTokenService
{
    private static final Logger log = LoggerFactory.getLogger(ExternalSignageTokenService.class);
    private static final long REFRESH_CHECK_DELAY_MS = 5 * 60_000L;
    private static final long REFRESH_SOON_WINDOW_MS = 60_000L;

    private String cachedAuthorization;
    private long cachedAuthorizationExpiresAt;

    @Autowired
    private ExternalSignageProperties properties;

    public String resolveAuthorizationHeader(String manualAuthorization)
    {
        if (StringUtils.isNotBlank(manualAuthorization))
        {
            return normalizeAuthorization(manualAuthorization);
        }
        if (supportsManagedAuthorization())
        {
            try
            {
                return getManagedAuthorizationHeader();
            }
            catch (ServiceException ex)
            {
                if (StringUtils.isNotBlank(properties.getAuthorization()))
                {
                    return normalizeAuthorization(properties.getAuthorization());
                }
                throw ex;
            }
        }
        if (StringUtils.isNotBlank(properties.getAuthorization()))
        {
            return normalizeAuthorization(properties.getAuthorization());
        }
        return null;
    }

    public boolean canAutoRefresh(String manualAuthorization)
    {
        return StringUtils.isBlank(manualAuthorization)
            && StringUtils.isNotBlank(properties.getLoginUrl())
            && StringUtils.isNotBlank(properties.getSn());
    }

    public synchronized void invalidateManagedToken()
    {
        cachedAuthorization = null;
        cachedAuthorizationExpiresAt = 0L;
    }

    public synchronized String refreshManagedAuthorizationHeader()
    {
        cachedAuthorization = loginAndBuildAuthorization();
        cachedAuthorizationExpiresAt = System.currentTimeMillis() + getManagedAuthorizationTtlMillis();
        return cachedAuthorization;
    }

    @Scheduled(fixedDelay = REFRESH_CHECK_DELAY_MS)
    public void refreshManagedAuthorizationIfNeeded()
    {
        if (!supportsManagedAuthorization())
        {
            return;
        }
        try
        {
            synchronized (this)
            {
                if (!isManagedAuthorizationUsable() || isManagedTokenExpiringSoon())
                {
                    refreshManagedAuthorizationHeader();
                }
            }
        }
        catch (Exception e)
        {
            log.warn("Refresh external signage authorization failed: {}", e.getMessage());
        }
    }

    private synchronized String getManagedAuthorizationHeader()
    {
        if (isManagedAuthorizationUsable())
        {
            return cachedAuthorization;
        }
        return refreshManagedAuthorizationHeader();
    }

    private boolean supportsManagedAuthorization()
    {
        return StringUtils.isNotBlank(properties.getLoginUrl())
            && StringUtils.isNotBlank(properties.getSn());
    }

    private boolean isManagedAuthorizationUsable()
    {
        return StringUtils.isNotBlank(cachedAuthorization)
            && cachedAuthorizationExpiresAt > System.currentTimeMillis();
    }

    private boolean isManagedTokenExpiringSoon()
    {
        return StringUtils.isNotBlank(cachedAuthorization)
            && cachedAuthorizationExpiresAt > 0L
            && (cachedAuthorizationExpiresAt - System.currentTimeMillis()) <= REFRESH_SOON_WINDOW_MS;
    }

    private long getManagedAuthorizationTtlMillis()
    {
        Integer minutes = properties.getAuthorizationRefreshMinutes();
        int ttlMinutes = minutes == null || minutes <= 0 ? 14 : minutes;
        return ttlMinutes * 60_000L;
    }

    private String loginAndBuildAuthorization()
    {
        if (StringUtils.isBlank(properties.getLoginUrl()))
        {
            throw new ServiceException("external.signage.login-url is not configured");
        }
        if (StringUtils.isBlank(properties.getSn()))
        {
            throw new ServiceException("external.signage.sn is not configured");
        }

        HttpURLConnection connection = null;
        try
        {
            URL url = new URL(properties.getLoginUrl());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Content-Type", "application/json;charset=UTF-8");

            JSONObject requestBody = new JSONObject();
            requestBody.put("sn", properties.getSn());
            byte[] bytes = requestBody.toJSONString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream outputStream = connection.getOutputStream())
            {
                outputStream.write(bytes);
                outputStream.flush();
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream()
                : connection.getErrorStream();
            String body = readAll(stream);
            if (status < 200 || status >= 300)
            {
                throw new ServiceException("External signage login http status " + status + ": " + body);
            }

            JSONObject response = JSONObject.parseObject(body);
            if (response == null)
            {
                throw new ServiceException("External signage login response is empty");
            }
            Integer code = response.getInteger("code");
            if (code == null || code != 200)
            {
                throw new ServiceException("External signage login failed: " + response.getString("msg"));
            }

            String token = extractToken(response.get("data"));
            if (StringUtils.isBlank(token))
            {
                throw new ServiceException("External signage login token is empty");
            }
            return normalizeAuthorization(token);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("Call external signage login failed: " + e.getMessage());
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    private String extractToken(Object data)
    {
        if (data == null)
        {
            return null;
        }
        if (data instanceof String)
        {
            return (String) data;
        }
        if (data instanceof JSONObject)
        {
            JSONObject json = (JSONObject) data;
            String token = firstNonBlank(
                json.getString("token"),
                json.getString("accessToken"),
                json.getString("authorization"),
                json.getString("data")
            );
            if (StringUtils.isNotBlank(token))
            {
                return token;
            }
        }
        return String.valueOf(data);
    }

    private String firstNonBlank(String... values)
    {
        if (values == null)
        {
            return null;
        }
        for (String value : values)
        {
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
        }
        return null;
    }

    private String normalizeAuthorization(String value)
    {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty())
        {
            return trimmed;
        }
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, 7))
        {
            return "Bearer " + trimmed.substring(7).trim();
        }
        return "Bearer " + trimmed;
    }

    private String readAll(InputStream stream) throws Exception
    {
        if (stream == null)
        {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)))
        {
            String line;
            while ((line = reader.readLine()) != null)
            {
                builder.append(line);
            }
        }
        return builder.toString();
    }
}
