# 切换开关（用 #prev 记录原状态，避免先 stop 再被 start 拉回去）
scoreboard players operation #prev sweeper.state = #state sweeper.state
execute if score #prev sweeper.state matches 1 run function sweeper:stop
execute if score #prev sweeper.state matches 0 run function sweeper:start
