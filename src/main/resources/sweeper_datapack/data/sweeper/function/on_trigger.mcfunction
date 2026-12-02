# 处理玩家的 /trigger 操作
execute if score @s sweeper.trigger matches 1 run function sweeper:toggle
execute if score @s sweeper.trigger matches 2 run function sweeper:menu
execute if score @s sweeper.trigger matches 3 run function sweeper:start
execute if score @s sweeper.trigger matches 4 run function sweeper:stop
execute if score @s sweeper.trigger matches 10 run function sweeper:interval/10s
execute if score @s sweeper.trigger matches 30 run function sweeper:interval/30s
execute if score @s sweeper.trigger matches 60 run function sweeper:interval/1min
execute if score @s sweeper.trigger matches 120 run function sweeper:interval/2min
execute if score @s sweeper.trigger matches 180 run function sweeper:interval/3min
execute if score @s sweeper.trigger matches 240 run function sweeper:interval/4min
execute if score @s sweeper.trigger matches 300 run function sweeper:interval/5min
execute if score @s sweeper.trigger matches 999 run function sweeper:sweep
execute if score @s sweeper.trigger matches 100 run tag @s add sweeper.ignore_bossbar
execute if score @s sweeper.trigger matches 101 run tag @s remove sweeper.ignore_bossbar
execute if score @s sweeper.trigger matches 110 run tag @s add sweeper.ignore_sound
execute if score @s sweeper.trigger matches 111 run tag @s remove sweeper.ignore_sound
execute if score @s sweeper.trigger matches 120 run tag @s add sweeper.ignore_message
execute if score @s sweeper.trigger matches 121 run tag @s remove sweeper.ignore_message
scoreboard players reset @s sweeper.trigger
