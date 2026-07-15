windows安装人大金仓文档：[windows安装人大金仓数据库保姆级_windows安装kdts-CSDN博客](https://blog.csdn.net/cgk_ALEM/article/details/144104337)

人大金仓数据迁移文档： https://blog.csdn.net/u013294657/article/details/128132670 

<font color=red>windows启动关闭kingbase</font>

1.按下"Win + R"组合键打开运行框。

2.输入命令：services.msc，并按回车键

3.找到kingbase9_R1_instance服务，<font color=red>右击鼠标-选择启动/停止</font>

<font color=red>启动迁移工具</font>：

方法1：

点击启动：kingbase的安装路径\KESRealPro\V009R001C002B0014\ClientTools\guitools\KDts\KDTS-WEB\bin\startup.bat

点击关闭：kingbase的安装路径\KESRealPro\V009R001C002B0014\ClientTools\guitools\KDts\KDTS-WEB\bin\shutdown.bat

启动成功访问：http://ip:54523/

默认用户名及密码：kingbase / kingbase

方法2：

windows搜索数据库迁移工具

<font color=red>如果访问不了先关闭再启动</font>



<font color=red>启动数据库开发工具</font>

windows中搜索数据库开发管理工具

 查看数据库连接数 https://www.cnblogs.com/QiFengGrowing/p/17680074.html

```
相关sql：

-- 查看最大并发连接量
show max_connections;
-- 查看当前连接数
select connections();
-- 查看连接详情
select * from sys_stat_activity;
-- 关闭空闲连接
SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE state='idle';
--查询license有效期
select GET_LICENSE_VALIDDAYS();
```

​	

```
-- 改表名
ALTER TABLE "health_education_2024"."sys_role" RENAME TO "sys_role_info";

--改字段名
ALTER TABLE "health_education_2024"."he_todo_task_sampling" RENAME "level" TO "level_num";

-- 新增字段
ALTER TABLE "health_education_2024"."he_question_result" ADD COLUMN survey_type character varying(500 char);

-- 给字段添加注释
COMMENT ON COLUMN "health_education_2024".he_question_result.survey_type IS '调查方式 0-自填式 1-询问式';
```

