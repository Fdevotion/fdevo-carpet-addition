# 清理掉落物（跳过白名单中的物品实体）
execute store result score #killed sweeper.killed run kill @e[type=minecraft:item,predicate=!sweeper:whitelist]
tellraw @a [{"text":"[扫地机] ","color":"gold"},{"text":"本次共清理了 ","color":"gray"},{"score":{"objective":"sweeper.killed","name":"#killed"},"color":"aqua"},{"text":" 堆掉落物","color":"gray"}]
execute as @a[tag=!sweeper.ignore_sound] at @s run playsound minecraft:block.note_block.pling voice @s ~ ~ ~ 1 2
