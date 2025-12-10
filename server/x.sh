#!/bin/bash

# 获取传入的参数
appname=$1

# 获取正在运行的 jar 包的 pid
pid=`ps -ef | grep $appname | grep 'java -jar' | awk '{printf $2}'`

#空值判断
if [ -z $pid ];
	then
		echo "$appname not find"
	else
		# 结束进程 -9 无条件结束
		kill -9 $pid
		check=`ps -ef | grep -w $pid | grep java`
		if [ -z $check ];
			then
				echo "Failed to end $appname pid:$pid"
			else
				echo "$appname is killed"
		fi
fi

docker stop 'red-project-backend'
# 先清除容器，再清除镜像
docker rm 'red-project-backend'
docker rmi 'red-project-backend'

# 删除状态为 EXITED 状态的容器
docker rm $(docker ps -qf status=exited)
# 删除虚悬镜像
echo y | docker image prune