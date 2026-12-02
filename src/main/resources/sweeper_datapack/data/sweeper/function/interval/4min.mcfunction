# 设置清理间隔：4 分钟
scoreboard players set #interval sweeper.interval 240
bossbar set sweeper:countdown max 240
function sweeper:reset_timer
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"清理间隔已设为 4 分钟","color":"green"}]
