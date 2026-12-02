# 每秒循环：处理玩家菜单触发、倒计时、提示音与血条
scoreboard players enable @a sweeper.trigger
execute as @a[scores={sweeper.trigger=1..}] run function sweeper:on_trigger

execute if score #state sweeper.state matches 0 run schedule clear sweeper:loop
execute if score #state sweeper.state matches 1 run scoreboard players remove #countdown sweeper.countdown 1
execute if score #state sweeper.state matches 1 if score #countdown sweeper.countdown matches ..0 run function sweeper:sweep
execute if score #state sweeper.state matches 1 if score #countdown sweeper.countdown matches ..0 run function sweeper:reset_timer

bossbar set sweeper:countdown name [{"score":{"objective":"sweeper.countdown","name":"#countdown"},"color":"#ff6100","underlined":true,"bold":true},{"text":"秒后清理掉落物","color":"#ffd900"}]
bossbar set sweeper:countdown players @a[tag=!sweeper.ignore_bossbar]
execute if score #countdown sweeper.countdown matches ..5 run bossbar set sweeper:countdown color red
execute if score #countdown sweeper.countdown matches 6..60 run bossbar set sweeper:countdown color yellow
execute if score #countdown sweeper.countdown matches 61.. run bossbar set sweeper:countdown color green

execute if score #countdown sweeper.countdown matches 10 run bossbar set sweeper:countdown value 10
execute if score #countdown sweeper.countdown matches 5 run bossbar set sweeper:countdown value 5
execute if score #countdown sweeper.countdown matches 4 run bossbar set sweeper:countdown value 4
execute if score #countdown sweeper.countdown matches 3 run bossbar set sweeper:countdown value 3
execute if score #countdown sweeper.countdown matches 2 run bossbar set sweeper:countdown value 2
execute if score #countdown sweeper.countdown matches 1 run bossbar set sweeper:countdown value 1

execute if score #countdown sweeper.countdown matches 10 run tellraw @a[tag=!sweeper.ignore_message] [{"text":"[扫地机] ","color":"gold"},{"text":"10秒后清理掉落物","color":"yellow"}]
execute if score #countdown sweeper.countdown matches 10 run execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 1
execute if score #countdown sweeper.countdown matches 5 run tellraw @a[tag=!sweeper.ignore_message] [{"text":"[扫地机] ","color":"gold"},{"text":"5秒后清理掉落物","color":"gold"}]
execute if score #countdown sweeper.countdown matches 5 run execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 1
execute if score #countdown sweeper.countdown matches 4 run tellraw @a[tag=!sweeper.ignore_message] [{"text":"[扫地机] ","color":"gold"},{"text":"4秒后清理掉落物","color":"gold"}]
execute if score #countdown sweeper.countdown matches 4 run execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 1
execute if score #countdown sweeper.countdown matches 3 run tellraw @a[tag=!sweeper.ignore_message] [{"text":"[扫地机] ","color":"gold"},{"text":"3秒后清理掉落物","color":"gold"}]
execute if score #countdown sweeper.countdown matches 3 run execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 1
execute if score #countdown sweeper.countdown matches 2 run tellraw @a[tag=!sweeper.ignore_message] [{"text":"[扫地机] ","color":"gold"},{"text":"2秒后清理掉落物","color":"gold"}]
execute if score #countdown sweeper.countdown matches 2 run execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 1
execute if score #countdown sweeper.countdown matches 1 run tellraw @a[tag=!sweeper.ignore_message] [{"text":"[扫地机] ","color":"gold"},{"text":"1秒后清理掉落物","color":"red"}]
execute if score #countdown sweeper.countdown matches 1 run execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 1

execute if score #state sweeper.state matches 1 run schedule function sweeper:loop 1s
