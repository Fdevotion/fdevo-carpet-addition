# 设置清理间隔：5 分钟
scoreboard players set #interval sweeper.interval 300
bossbar set sweeper:countdown max 300
function sweeper:reset_timer
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"清理间隔已设为 5 分钟","color":"green"}]
