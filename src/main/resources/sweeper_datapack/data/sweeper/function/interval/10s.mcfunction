# 设置清理间隔：10 秒
scoreboard players set #interval sweeper.interval 10
bossbar set sweeper:countdown max 10
function sweeper:reset_timer
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"清理间隔已设为 10 秒","color":"green"}]
