# 检测「抬头看天 + 下蹲」手势（每个玩家每 tick 执行一次）
# 1. 记录是否抬头：pitch = Rotation[1] * 100，向上为负；-6000 表示抬头 60 度以上
tag @s remove sweeper.looking_up
execute store result score #pitch sweeper.pitch run data get entity @s Rotation[1] 100
execute if score #pitch sweeper.pitch matches ..-6000 run tag @s add sweeper.looking_up

# 2. 不在「抬头 + 下蹲」状态时重置，允许下一次触发
execute unless entity @s[tag=sweeper.looking_up] run tag @s remove sweeper.gesture_done
execute unless predicate sweeper:is_sneaking run tag @s remove sweeper.gesture_done

# 3. 抬头且下蹲 → 打开菜单（保持姿势不会重复弹出）
execute if entity @s[tag=sweeper.looking_up] if predicate sweeper:is_sneaking unless entity @s[tag=sweeper.gesture_done] run function sweeper:gesture_trigger
