# 恢复运行状态（不播报，用于加载/重载时按保存的状态继续）
execute if score #interval sweeper.interval matches 10 run bossbar set sweeper:countdown max 10
execute if score #interval sweeper.interval matches 30 run bossbar set sweeper:countdown max 30
execute if score #interval sweeper.interval matches 60 run bossbar set sweeper:countdown max 60
execute if score #interval sweeper.interval matches 120 run bossbar set sweeper:countdown max 120
execute if score #interval sweeper.interval matches 180 run bossbar set sweeper:countdown max 180
execute if score #interval sweeper.interval matches 240 run bossbar set sweeper:countdown max 240
execute if score #interval sweeper.interval matches 300 run bossbar set sweeper:countdown max 300
function sweeper:reset_timer
bossbar set sweeper:countdown visible true
schedule clear sweeper:loop
schedule function sweeper:loop 1s
