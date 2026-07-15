package com.ruoyi.projects.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ExternalSignageHttpClient
{
    @Autowired
    private ExternalSignageTokenService tokenService;

    public String get(String urlText, String manualAuthorization, String apiName)
    {
        String authorization = tokenService.resolveAuthorizationHeader(manualAuthorization);
        HttpResponse first = executeGet(urlText, authorization, apiName);
        if (first.success())
        {
            return first.body;
        }
        if (tokenService.canAutoRefresh(manualAuthorization) && shouldRetryWithFreshToken(first))
        {
            tokenService.invalidateManagedToken();
            String refreshedAuthorization = tokenService.refreshManagedAuthorizationHeader();
            HttpResponse second = executeGet(urlText, refreshedAuthorization, apiName);
            if (second.success())
            {
                return second.body;
            }
            throw new ServiceException(buildHttpError(apiName, second));
        }
        throw new ServiceException(buildHttpError(apiName, first));
    }

    private HttpResponse executeGet(String urlText, String authorization, String apiName)
    {
        HttpURLConnection connection = null;
        try
        {
            URL url = new URL(urlText);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/json");
            if (StringUtils.isNotBlank(authorization))
            {
                connection.setRequestProperty("Authorization", authorization);
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream()
                : connection.getErrorStream();
            String body = readAll(stream);
            return new HttpResponse(status, body);
        }
        catch (Exception e)
        {
            throw new ServiceException("Call external " + apiName + " api failed: " + e.getMessage());
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    private boolean shouldRetryWithFreshToken(HttpResponse response)
    {
        if (response == null)
        {
            return false;
        }
        if (response.status == 401 || response.status == 403)
        {
            return true;
        }
        String body = response.body == null ? "" : response.body;
        return containsAny(body,
            "unauthorized",
            "forbidden",
            "invalid token",
            "token expired",
            "\"code\":401",
            "\"code\":403"
        );
    }

    private boolean containsAny(String text, String... keywords)
    {
        if (text == null || keywords == null)
        {
            return false;
        }
        String source = text.toLowerCase();
        for (String keyword : keywords)
        {
            if (keyword != null && source.contains(keyword.toLowerCase()))
            {
                return true;
            }
        }
        return false;
    }

    private String buildHttpError(String apiName, HttpResponse response)
    {
        return "External " + apiName + " api http status " + response.status + ": " + response.body;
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

    private static class HttpResponse
    {
        private final int status;
        private final String body;

        private HttpResponse(int status, String body)
        {
            this.status = status;
            this.body = body == null ? "" : body;
        }

        private boolean success()
        {
            return status >= 200 && status < 300;
        }
    }
}
