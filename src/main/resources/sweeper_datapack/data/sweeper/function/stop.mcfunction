# 关闭扫地机
execute if score #state sweeper.state matches 1 run tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"已关闭","color":"red"}]
scoreboard players set #state sweeper.state 0
schedule clear sweeper:loop
bossbar set sweeper:countdown visible false
