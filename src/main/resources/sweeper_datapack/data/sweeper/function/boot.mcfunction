# 每次进入世界时由 mod 调用：扫地机一律先待机，不自动开、不播报。
# 要开扫地机：抬头看天 + 下蹲打开面板点 [开启]，或 /fca sweeper on，或在聊天栏 /trigger sweeper.trigger set 3。
scoreboard players set #state sweeper.state 0
schedule clear sweeper:loop
bossbar set sweeper:countdown visible false
