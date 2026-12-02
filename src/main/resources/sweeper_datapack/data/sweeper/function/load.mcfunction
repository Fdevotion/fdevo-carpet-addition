# 加载时初始化，并按上次保存的开关状态恢复（不会强行打开）
scoreboard objectives add sweeper.interval dummy
scoreboard objectives add sweeper.countdown dummy
scoreboard objectives add sweeper.state dummy
scoreboard objectives add sweeper.killed dummy
scoreboard objectives add sweeper.trigger trigger
scoreboard objectives add sweeper.pitch dummy

# 默认值：间隔 300 秒（5 分钟），首次安装默认开启
execute unless score #interval sweeper.interval = #interval sweeper.interval run scoreboard players set #interval sweeper.interval 300
execute unless score #state sweeper.state = #state sweeper.state run scoreboard players set #state sweeper.state 1

bossbar add sweeper:countdown {"text":"掉落物清理"}
bossbar set sweeper:countdown max 300
bossbar set sweeper:countdown color yellow

execute if score #state sweeper.state matches 1 run function sweeper:resume
execute if score #state sweeper.state matches 0 run schedule clear sweeper:loop
execute if score #state sweeper.state matches 0 run bossbar set sweeper:countdown visible false
