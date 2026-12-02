# 设置清理间隔：2 分钟
scoreboard players set #interval sweeper.interval 120
bossbar set sweeper:countdown max 120
function sweeper:reset_timer
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"清理间隔已设为 2 分钟","color":"green"}]
