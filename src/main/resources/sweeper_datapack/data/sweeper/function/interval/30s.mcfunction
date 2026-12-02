# 设置清理间隔：30 秒
scoreboard players set #interval sweeper.interval 30
bossbar set sweeper:countdown max 30
function sweeper:reset_timer
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"清理间隔已设为 30 秒","color":"green"}]
