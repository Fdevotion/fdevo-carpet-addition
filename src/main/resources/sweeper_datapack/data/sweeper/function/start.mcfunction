# 开启扫地机
scoreboard players set #state sweeper.state 1
function sweeper:resume
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"已开启","color":"green"}]
