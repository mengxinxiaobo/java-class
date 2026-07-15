<!--<!DOCTYPE html>-->
<!--<html lang="zh-CN">-->
<!--<head>-->
<!--  <meta charset="UTF-8">-->
<!--  <meta name="viewport" content="width=device-width, initial-scale=1.0">-->
<!--  <title>电子班牌 - 网页版</title>-->
<!--  <style>-->
<!--    /* 全局基础重置与背景 */-->
<!--    * {-->
<!--      box-sizing: border-box;-->
<!--      margin: 0;-->
<!--      padding: 0;-->
<!--      font-family: "PingFang SC", "Microsoft YaHei", sans-serif;-->
<!--    }-->
<!--    body {-->
<!--      background-color: #2E5A88;-->
<!--      height: 100vh;-->
<!--      padding: 24px;-->
<!--      display: flex;-->
<!--      flex-direction: column;-->
<!--      overflow: hidden; /* 防止大屏出现全局滚动条 */-->
<!--    }-->

<!--    /* 顶部基础信息栏 */-->
<!--    .top-header {-->
<!--      background-color: #1E4068;-->
<!--      padding: 20px;-->
<!--      margin-bottom: 20px;-->
<!--      border-radius: 8px;-->
<!--      display: flex;-->
<!--      justify-content: space-between;-->
<!--      align-items: center;-->
<!--    }-->
<!--    .room-info {-->
<!--      padding-left: 16px;-->
<!--    }-->
<!--    .room-code {-->
<!--      color: #FFFFFF;-->
<!--      font-size: 52px;-->
<!--      font-weight: bold;-->
<!--      line-height: 1.1;-->
<!--    }-->
<!--    .room-detail {-->
<!--      display: flex;-->
<!--      align-items: center;-->
<!--      margin-top: 8px;-->
<!--      color: #E0E0E0;-->
<!--      font-size: 20px;-->
<!--    }-->
<!--    .dot {-->
<!--      width: 4px;-->
<!--      height: 4px;-->
<!--      background-color: #FFFFFF;-->
<!--      border-radius: 50%;-->
<!--      margin: 0 8px;-->
<!--    }-->
<!--    .status-info {-->
<!--      padding-right: 16px;-->
<!--      text-align: right;-->
<!--      display: flex;-->
<!--      flex-direction: column;-->
<!--      align-items: flex-end;-->
<!--    }-->
<!--    .room-status {-->
<!--      background-color: #4CAF50;-->
<!--      color: #FFFFFF;-->
<!--      font-size: 18px;-->
<!--      font-weight: bold;-->
<!--      padding: 4px 12px;-->
<!--      border-radius: 4px;-->
<!--      display: inline-block;-->
<!--    }-->
<!--    .datetime {-->
<!--      color: #FFFFFF;-->
<!--      font-size: 20px;-->
<!--      margin-top: 8px;-->
<!--    }-->

<!--    /* 中部功能区：课程信息 + 预约信息 */-->
<!--    .middle-section {-->
<!--      display: flex;-->
<!--      gap: 24px;-->
<!--      margin-bottom: 20px;-->
<!--      height: 280px; /* 对应原XML的280dp */-->
<!--    }-->
<!--    .card {-->
<!--      background-color: #FFFFFF;-->
<!--      border-radius: 12px;-->
<!--      box-shadow: 0 4px 8px rgba(0,0,0,0.15);-->
<!--      padding: 16px;-->
<!--      flex: 1;-->
<!--      display: flex;-->
<!--      flex-direction: column;-->
<!--    }-->
<!--    .card-title {-->
<!--      color: #FFFFFF;-->
<!--      font-size: 22px;-->
<!--      font-weight: bold;-->
<!--      text-align: center;-->
<!--      padding: 8px;-->
<!--      border-radius: 4px;-->
<!--    }-->
<!--    .bg-blue { background-color: #6CB0D6; }-->
<!--    .bg-gold { background-color: #D6A531; }-->

<!--    .scroll-area {-->
<!--      margin-top: 12px;-->
<!--      overflow-y: auto;-->
<!--      flex: 1;-->
<!--    }-->
<!--    /* 隐藏滚动条让大屏更美观 */-->
<!--    .scroll-area::-webkit-scrollbar { display: none; }-->

<!--    .list-item {-->
<!--      background-color: #F5F5F5;-->
<!--      padding: 12px;-->
<!--      border-radius: 6px;-->
<!--      margin-bottom: 12px;-->
<!--    }-->
<!--    .list-item:last-child { margin-bottom: 0; }-->
<!--    .item-title {-->
<!--      color: #333333;-->
<!--      font-size: 20px;-->
<!--      font-weight: bold;-->
<!--    }-->
<!--    .item-subtitle {-->
<!--      color: #666666;-->
<!--      font-size: 18px;-->
<!--      margin-top: 4px;-->
<!--    }-->
<!--    .item-alert {-->
<!--      color: #D84C4C;-->
<!--      font-size: 16px;-->
<!--      margin-top: 4px;-->
<!--    }-->

<!--    /* 考勤统计区域 */-->
<!--    .stats-section {-->
<!--      background-color: #FFFFFF;-->
<!--      border-radius: 12px;-->
<!--      box-shadow: 0 4px 8px rgba(0,0,0,0.15);-->
<!--      padding: 16px;-->
<!--      margin-bottom: 20px;-->
<!--    }-->
<!--    .stats-title {-->
<!--      color: #D84C4C;-->
<!--      font-size: 24px;-->
<!--      font-weight: bold;-->
<!--      text-align: center;-->
<!--    }-->
<!--    .stats-container {-->
<!--      display: flex;-->
<!--      justify-content: space-around;-->
<!--      margin-top: 12px;-->
<!--      text-align: center;-->
<!--    }-->
<!--    .stat-box { flex: 1; }-->
<!--    .stat-label {-->
<!--      color: #666666;-->
<!--      font-size: 18px;-->
<!--    }-->
<!--    .stat-value {-->
<!--      color: #333333;-->
<!--      font-size: 32px;-->
<!--      font-weight: bold;-->
<!--      margin-top: 4px;-->
<!--    }-->
<!--    .text-green { color: #4CAF50; }-->
<!--    .text-orange { color: #FF9800; font-size: 20px; line-height: 40px; }-->

<!--    /* 公共信息发布区域 */-->
<!--    .public-info-section {-->
<!--      background-color: #FFFFFF;-->
<!--      border-radius: 12px;-->
<!--      box-shadow: 0 4px 8px rgba(0,0,0,0.15);-->
<!--      padding: 16px;-->
<!--      flex: 1; /* 撑满底部剩余空间 */-->
<!--      display: flex;-->
<!--      flex-direction: column;-->
<!--      overflow: hidden;-->
<!--    }-->
<!--    .info-title {-->
<!--      background-color: #4472C4;-->
<!--      color: #FFFFFF;-->
<!--      font-size: 22px;-->
<!--      font-weight: bold;-->
<!--      text-align: center;-->
<!--      padding: 8px;-->
<!--      border-radius: 4px;-->
<!--    }-->

<!--    /* 跑马灯滚动效果实现 */-->
<!--    .marquee-container {-->
<!--      margin-top: 12px;-->
<!--      overflow: hidden;-->
<!--      position: relative;-->
<!--      flex: 1;-->
<!--      display: flex;-->
<!--      align-items: center;-->
<!--    }-->
<!--    .marquee-text {-->
<!--      color: #333333;-->
<!--      font-size: 22px; /* 字体稍微调大更适合大屏阅读 */-->
<!--      white-space: nowrap;-->
<!--      position: absolute;-->
<!--      animation: marquee 20s linear infinite;-->
<!--    }-->
<!--    @keyframes marquee {-->
<!--      0%   { left: 100%; }-->
<!--      100% { left: -100%; }-->
<!--    }-->
<!--  </style>-->
<!--</head>-->
<!--<body>-->

<!--<header class="top-header">-->
<!--  <div class="room-info">-->
<!--    <div class="room-code" id="tv_room_code">A-101</div>-->
<!--    <div class="room-detail">-->
<!--      <span id="tv_room_dept">党校培训一室</span>-->
<!--      <div class="dot"></div>-->
<!--      <span id="tv_room_usage">党员培训</span>-->
<!--    </div>-->
<!--  </div>-->
<!--  <div class="status-info">-->
<!--    <div class="room-status" id="tv_room_status">使用中</div>-->
<!--    <div class="datetime" id="tv_datetime">2026年1月1日 星期一</div>-->
<!--  </div>-->
<!--</header>-->

<!--<section class="middle-section">-->
<!--  <div class="card">-->
<!--    <div class="card-title bg-blue">当前课程信息</div>-->
<!--    <div class="scroll-area" id="course_list">-->
<!--      <div class="list-item">-->
<!--        <div class="item-title">习近平新时代中国特色社会主义思想</div>-->
<!--        <div class="item-subtitle">主讲人：王教授 | 09:00-11:30</div>-->
<!--        <div class="item-alert">预告：下节课程 党的二十大精神解读 14:00开始</div>-->
<!--      </div>-->
<!--      <div class="list-item">-->
<!--        <div class="item-title">党章党规学习</div>-->
<!--        <div class="item-subtitle">主讲人：李老师 | 14:00-16:30</div>-->
<!--      </div>-->
<!--    </div>-->
<!--  </div>-->

<!--  <div class="card">-->
<!--    <div class="card-title bg-gold">预约信息</div>-->
<!--    <div class="scroll-area" id="reservation_list">-->
<!--      <div class="list-item">-->
<!--        <div class="item-title">今日预约</div>-->
<!--        <div class="item-subtitle">16:40-18:00 | 党支部会议 | 张主任</div>-->
<!--      </div>-->
<!--      <div class="list-item">-->
<!--        <div class="item-title">明日预约</div>-->
<!--        <div class="item-subtitle">09:00-12:00 | 新党员培训 | 刘书记</div>-->
<!--        <div class="item-subtitle" style="margin-top:4px;">14:00-17:00 | 党课学习 | 王教授</div>-->
<!--      </div>-->
<!--    </div>-->
<!--  </div>-->
<!--</section>-->

<!--<section class="stats-section">-->
<!--  <div class="stats-title">考勤统计</div>-->
<!--  <div class="stats-container">-->
<!--    <div class="stat-box">-->
<!--      <div class="stat-label">应到人数</div>-->
<!--      <div class="stat-value" id="stat_total">50</div>-->
<!--    </div>-->
<!--    <div class="stat-box">-->
<!--      <div class="stat-label">实到人数</div>-->
<!--      <div class="stat-value text-green" id="stat_actual">49</div>-->
<!--    </div>-->
<!--    <div class="stat-box">-->
<!--      <div class="stat-label">缺勤情况</div>-->
<!--      <div class="stat-value text-orange" id="stat_absent">病假1人</div>-->
<!--    </div>-->
<!--  </div>-->
<!--</section>-->

<!--<section class="public-info-section">-->
<!--  <div class="info-title">校园公告 党建宣传</div>-->
<!--  <div class="marquee-container">-->
<!--    <div class="marquee-text" id="tv_public_info">-->
<!--      【重要通知】2026年度党员培训计划已发布，请各支部组织学习；党建宣传：深入学习贯彻党的二十大精神，推动党校工作高质量发展；办学成果：我校获评省级党建示范基地，师资建设再上新台阶。-->

<!--    </div>-->
<!--  </div>-->
<!--</section>-->




<!--<script>-->
<!--  // 1. 初始化 WebSocket 连接 (请确保 IP 和端口正确)-->
<!--  const wsUrl = "ws://192.168.196.65:8080/websocket/terminal";-->
<!--  let socket;-->

<!--  function connectWebSocket() {-->
<!--    console.log("正在尝试连接 WebSocket...");-->
<!--    socket = new WebSocket(wsUrl);-->

<!--    // 2. 连接成功时的回调-->
<!--    socket.onopen = function(event) {-->
<!--      console.log("✅ WebSocket 连接成功！");-->

<!--      // 可以在这里给后端发个身份认证或初始状态-->
<!--      const initData = { macAddress: "AA:BB:CC:DD:EE:FF", status: "online" };-->
<!--      socket.send(JSON.stringify(initData));-->
<!--    };-->

<!--    // 3. 收到后端推送消息时的回调（核心测试点）-->
<!--    socket.onmessage = function(event) {-->
<!--      console.log("📩 收到后端实时推送的数据: ", event.data);-->

<!--      try {-->
<!--        // 假设后端推过来的是 JSON，尝试解析它-->
<!--        const response = JSON.parse(event.data);-->

<!--        // 如果后端推送了新的通知，我们立刻更新界面底部的跑马灯文字-->
<!--        if (response.cmd === "UPDATE_NOTICE" && response.data.content) {-->
<!--          document.getElementById("tv_public_info").innerText = response.data.content;-->
<!--          console.log("✨ 界面已更新！");-->
<!--        }-->
<!--      } catch (e) {-->
<!--        // 如果推过来的只是普通字符串，直接显示-->
<!--        document.getElementById("tv_public_info").innerText = "收到消息: " + event.data;-->
<!--      }-->
<!--    };-->

<!--    // 4. 连接关闭或发生错误时的回调-->
<!--    socket.onclose = function(event) {-->
<!--      console.warn("❌ WebSocket 连接已断开，3秒后尝试重连...");-->
<!--      setTimeout(connectWebSocket, 3000); // 简单的断线重连机制-->
<!--    };-->

<!--    socket.onerror = function(error) {-->
<!--      console.error("⚠️ WebSocket 发生错误: ", error);-->
<!--    };-->
<!--  }-->

<!--  // 页面加载完成后，立刻启动连接-->
<!--  window.onload = connectWebSocket;-->
<!--</script>-->


<!--</body>-->
<!--</html>-->


<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>电子班牌 - 网页版</title>
  <style>
    /* 全局基础重置与背景 */
    * {
      box-sizing: border-box;
      margin: 0;
      padding: 0;
      font-family: "PingFang SC", "Microsoft YaHei", sans-serif;
    }
    body {
      background-color: #2E5A88;
      height: 100vh;
      padding: 24px;
      display: flex;
      flex-direction: column;
      overflow: hidden; /* 防止大屏出现全局滚动条 */
    }

    /* 顶部基础信息栏 */
    .top-header {
      background-color: #1E4068;
      padding: 20px;
      margin-bottom: 20px;
      border-radius: 8px;
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .room-info {
      padding-left: 16px;
    }
    .room-code {
      color: #FFFFFF;
      font-size: 52px;
      font-weight: bold;
      line-height: 1.1;
    }
    .room-detail {
      display: flex;
      align-items: center;
      margin-top: 8px;
      color: #E0E0E0;
      font-size: 20px;
    }
    .dot {
      width: 4px;
      height: 4px;
      background-color: #FFFFFF;
      border-radius: 50%;
      margin: 0 8px;
    }
    .status-info {
      padding-right: 16px;
      text-align: right;
      display: flex;
      flex-direction: column;
      align-items: flex-end;
    }
    .room-status {
      background-color: #4CAF50;
      color: #FFFFFF;
      font-size: 18px;
      font-weight: bold;
      padding: 4px 12px;
      border-radius: 4px;
      display: inline-block;
    }
    .datetime {
      color: #FFFFFF;
      font-size: 20px;
      margin-top: 8px;
    }

    /* 中部功能区：课程信息 + 预约信息 */
    .middle-section {
      display: flex;
      gap: 24px;
      margin-bottom: 20px;
      height: 280px; /* 对应原XML的280dp */
    }
    .card {
      background-color: #FFFFFF;
      border-radius: 12px;
      box-shadow: 0 4px 8px rgba(0,0,0,0.15);
      padding: 16px;
      flex: 1;
      display: flex;
      flex-direction: column;
    }
    .card-title {
      color: #FFFFFF;
      font-size: 22px;
      font-weight: bold;
      text-align: center;
      padding: 8px;
      border-radius: 4px;
    }
    .push-toolbar {
      display: flex;
      gap: 8px;
      align-items: center;
      margin-top: 10px;
    }
    .push-input {
      flex: 1;
      border: 1px solid #dcdfe6;
      border-radius: 4px;
      padding: 6px 8px;
      font-size: 14px;
    }
    .push-button {
      border: none;
      border-radius: 4px;
      background: #409EFF;
      color: #fff;
      padding: 7px 12px;
      cursor: pointer;
    }
    .push-status {
      margin-top: 6px;
      font-size: 13px;
      color: #666;
    }
    .bg-blue { background-color: #6CB0D6; }
    .bg-gold { background-color: #D6A531; }

    .scroll-area {
      margin-top: 12px;
      overflow-y: auto;
      flex: 1;
    }
    /* 隐藏滚动条让大屏更美观 */
    .scroll-area::-webkit-scrollbar { display: none; }

    .list-item {
      background-color: #F5F5F5;
      padding: 12px;
      border-radius: 6px;
      margin-bottom: 12px;
    }
    .list-item:last-child { margin-bottom: 0; }
    .item-title {
      color: #333333;
      font-size: 20px;
      font-weight: bold;
    }
    .item-subtitle {
      color: #666666;
      font-size: 18px;
      margin-top: 4px;
    }
    .item-alert {
      color: #D84C4C;
      font-size: 16px;
      margin-top: 4px;
    }

    /* 考勤统计区域 */
    .stats-section {
      background-color: #FFFFFF;
      border-radius: 12px;
      box-shadow: 0 4px 8px rgba(0,0,0,0.15);
      padding: 16px;
      margin-bottom: 20px;
    }
    .stats-title {
      color: #D84C4C;
      font-size: 24px;
      font-weight: bold;
      text-align: center;
    }
    .stats-container {
      display: flex;
      justify-content: space-around;
      margin-top: 12px;
      text-align: center;
    }
    .stat-box { flex: 1; }
    .stat-label {
      color: #666666;
      font-size: 18px;
    }
    .stat-value {
      color: #333333;
      font-size: 32px;
      font-weight: bold;
      margin-top: 4px;
    }
    .text-green { color: #4CAF50; }
    .text-orange { color: #FF9800; font-size: 20px; line-height: 40px; }

    /* 公共信息发布区域 */
    .public-info-section {
      background-color: #FFFFFF;
      border-radius: 12px;
      box-shadow: 0 4px 8px rgba(0,0,0,0.15);
      padding: 16px;
      flex: 1; /* 撑满底部剩余空间 */
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }
    .info-title {
      background-color: #4472C4;
      color: #FFFFFF;
      font-size: 22px;
      font-weight: bold;
      text-align: center;
      padding: 8px;
      border-radius: 4px;
    }

    /* 跑马灯滚动效果实现 */
    .marquee-container {
      margin-top: 12px;
      overflow: hidden;
      position: relative;
      flex: 1;
      display: flex;
      align-items: center;
    }
    .marquee-text {
      color: #333333;
      font-size: 22px; /* 字体稍微调大更适合大屏阅读 */
      white-space: nowrap;
      position: absolute;
      animation: marquee 20s linear infinite;
    }
    @keyframes marquee {
      0%   { left: 100%; }
      100% { left: -100%; }
    }
  </style>
</head>
<body>

<header class="top-header">
  <div class="room-info">
    <div class="room-code" id="tv_room_code">A-101</div>
    <div class="room-detail">
      <span id="tv_room_dept">党校培训一室</span>
      <div class="dot"></div>
      <span id="tv_room_usage">党员培训</span>
    </div>
  </div>
  <div class="status-info">
    <div class="room-status" id="tv_room_status">使用中</div>
    <div class="datetime" id="tv_datetime">2026年1月1日 星期一</div>
  </div>
</header>

<section class="middle-section">
  <div class="card">
    <div class="card-title bg-blue">当前课程信息</div>
    <div class="push-toolbar">
      <input id="push_mac" class="push-input" placeholder="留空群发，或输入目标macAddress" />
      <button class="push-button" onclick="pushCoursesToAndroid()">推送到安卓</button>
    </div>
    <div id="push_status" class="push-status">尚未推送</div>
    <div class="scroll-area" id="course_list">
      <div class="list-item">
        <div class="item-title">正在等待课程数据...</div>
        <div class="item-subtitle">请连接后端获取最新排课</div>
      </div>
    </div>
  </div>

  <div class="card">
    <div class="card-title bg-gold">预约信息</div>
    <div class="scroll-area" id="reservation_list">
      <div class="list-item">
        <div class="item-title">今日预约</div>
        <div class="item-subtitle">16:40-18:00 | 党支部会议 | 张主任</div>
      </div>
      <div class="list-item">
        <div class="item-title">明日预约</div>
        <div class="item-subtitle">09:00-12:00 | 新党员培训 | 刘书记</div>
        <div class="item-subtitle" style="margin-top:4px;">14:00-17:00 | 党课学习 | 王教授</div>
      </div>
    </div>
  </div>
</section>

<section class="stats-section">
  <div class="stats-title">考勤统计</div>
  <div class="stats-container">
    <div class="stat-box">
      <div class="stat-label">应到人数</div>
      <div class="stat-value" id="stat_total">-</div>
    </div>
    <div class="stat-box">
      <div class="stat-label">实到人数</div>
      <div class="stat-value text-green" id="stat_actual">-</div>
    </div>
    <div class="stat-box">
      <div class="stat-label">缺勤情况</div>
      <div class="stat-value text-orange" id="stat_absent">-</div>
    </div>
  </div>
</section>

<section class="public-info-section">
  <div class="info-title">校园公告 党建宣传</div>
  <div class="marquee-container">
    <div class="marquee-text" id="tv_public_info">
      【初始化】系统正在连接服务器，请稍候...
    </div>
  </div>
</section>

<script>
  // 1. 初始化 WebSocket 连接 (请确保 IP 和端口与你的若依后端完全一致)
  const wsUrl = "ws://192.168.196.65:8080/websocket/terminal";
  let socket;

  function connectWebSocket() {
    console.log("正在尝试连接 WebSocket...");
    socket = new WebSocket(wsUrl);

    // 连接成功
    socket.onopen = function(event) {
      console.log("✅ WebSocket 连接成功！");
      // 初始联络，发送设备 MAC 等信息
      const initData = { macAddress: "AA:BB:CC:DD:EE:FF", status: "online" };
      socket.send(JSON.stringify(initData));
    };

    // 收到后端推送的数据
    socket.onmessage = function(event) {
      console.log("📩 收到后端实时推送的数据: ", event.data);

      try {
        const response = JSON.parse(event.data);

        // 场景一：更新底部跑马灯公告
        if (response.cmd === "UPDATE_NOTICE") {
          document.getElementById("tv_public_info").innerText = response.data.content;
          console.log("✨ 公告已动态更新！");
        }

        // 场景二：更新考勤统计人数
        if (response.cmd === "UPDATE_ATTENDANCE") {
          document.getElementById("stat_total").innerText = response.data.total;
          document.getElementById("stat_actual").innerText = response.data.actual;
          document.getElementById("stat_absent").innerText = response.data.absentInfo;
          console.log("✨ 考勤数据已动态更新！");
        }

        // 场景三：动态刷新当前的课程列表
        if (response.cmd === "UPDATE_COURSES") {
          const courseListDiv = document.getElementById("course_list");
          courseListDiv.innerHTML = ""; // 先清空旧数据

          // 遍历数组，拼装 HTML
          response.data.courses.forEach(course => {
            let alertHtml = course.alert ? `<div class="item-alert">${course.alert}</div>` : '';
            let itemHtml = `
                <div class="list-item">
                  <div class="item-title">${course.title}</div>
                  <div class="item-subtitle">主讲人：${course.teacher} | ${course.time}</div>
                  ${alertHtml}
                </div>
              `;
            courseListDiv.innerHTML += itemHtml;
          });
          console.log("✨ 课程列表已动态更新！");
        }

      } catch (e) {
        // 容错处理：如果推来的不是 JSON
        console.error("解析数据失败，或者收到了非 JSON 格式的消息", e);
      }
    };

    // 连接断开时的自动重连机制
    socket.onclose = function(event) {
      console.warn("❌ WebSocket 连接已断开，3秒后尝试重连...");
      document.getElementById("tv_public_info").innerText = "⚠️ 网络连接已断开，正在尝试重连...";
      setTimeout(connectWebSocket, 3000);
    };

    socket.onerror = function(error) {
      console.error("⚠️ WebSocket 发生错误: ", error);
    };
  }

  // 页面加载完成后，立刻启动连接
  window.onload = connectWebSocket;

  function collectCoursesFromDom() {
    const courseNodes = document.querySelectorAll("#course_list .list-item");
    const courses = [];
    courseNodes.forEach(node => {
      const title = (node.querySelector(".item-title") || {}).innerText || "";
      const subTitle = (node.querySelector(".item-subtitle") || {}).innerText || "";
      const alert = (node.querySelector(".item-alert") || {}).innerText || "";
      let teacher = "";
      let time = "";
      const splitByTeacher = subTitle.split("主讲人：");
      if (splitByTeacher.length > 1) {
        const rightPart = splitByTeacher[1];
        const teacherAndTime = rightPart.split("|");
        teacher = (teacherAndTime[0] || "").trim();
        time = (teacherAndTime[1] || "").trim();
      }
      courses.push({ title, teacher, time, alert });
    });
    return courses;
  }

  async function pushCoursesToAndroid() {
    const statusEl = document.getElementById("push_status");
    const macAddress = (document.getElementById("push_mac").value || "").trim();
    const courses = collectCoursesFromDom();
    const payload = {
      cmd: "UPDATE_COURSES",
      data: { courses: courses }
    };
    if (macAddress) {
      payload.macAddress = macAddress;
    }
    statusEl.innerText = "正在推送...";
    try {
      const resp = await fetch("/terminal/device/api/android/push", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      const json = await resp.json();
      if (json.code === 200) {
        statusEl.innerText = "推送成功：" + json.msg;
      } else {
        statusEl.innerText = "推送失败：" + (json.msg || "未知错误");
      }
    } catch (e) {
      statusEl.innerText = "推送异常：" + e.message;
    }
  }
</script>

</body>
</html>
