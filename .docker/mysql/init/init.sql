create database if not exists second_brain;

use second_brain;

create table if not exists user
(
    id          bigint primary key comment '主键id',
    username    varchar(255) not null comment '用户名',
    unique key uk_username(username),
    password    varchar(255) not null comment '密码',
    status      tinyint default 1 comment '用户状态 1:正常 0:禁用',
    create_time timestamp default current_timestamp comment '创建时间',
    update_time timestamp default current_timestamp on update current_timestamp comment '更新时间'
    ) comment ='用户表';

-- 用户数据（昵称/邮箱/电话已迁至 user_profile 表）
INSERT INTO user (id, username, password, status)
VALUES (1, 'admin', '$2a$12$t4P9MYX7l.aXIP5A1Xgd4OkMUFqNXcd7V7lS8tCQxMMYYFNeokoji', 1),
       (2, 'zhangsan', '$2a$12$t4P9MYX7l.aXIP5A1Xgd4OkMUFqNXcd7V7lS8tCQxMMYYFNeokoji', 1),
       (3, 'lisi', '$2a$12$t4P9MYX7l.aXIP5A1Xgd4OkMUFqNXcd7V7lS8tCQxMMYYFNeokoji', 1);


create table if not exists user_role
(
    id          bigint primary key comment '主键id',
    user_id     bigint not null comment '用户id',
    unique key uk_user_id(user_id),
    roles       JSON      DEFAULT NULL COMMENT '角色字段列表',
    permissions JSON      DEFAULT NULL COMMENT '权限字段列表',
    create_time timestamp default current_timestamp comment '创建时间',
    update_time timestamp default current_timestamp on update current_timestamp comment '更新时间'
) comment ='用户权限表';



-- 用户角色数据
INSERT INTO user_role (id,
                       user_id,
                       roles,
                       permissions)
VALUES (1, 1, JSON_ARRAY('ADMIN', 'USER'), JSON_ARRAY(
        'user:add',
        'user:update',
        'user:delete',
        'note:add',
        'note:update',
        'note:delete')),
       (2, 2, JSON_ARRAY('USER'), JSON_ARRAY('note:add', 'note:update')),
       (3, 3, JSON_ARRAY('GUEST'), JSON_ARRAY('note:view'));


create table if not exists user_profile(
                                           id          bigint primary key comment '主键id',
                                           user_id     bigint not null comment '用户id',
                                           unique key uk_user_id(user_id),
                                           nickname    varchar(255) default null comment '用户昵称',
                                           email       varchar(255) default null comment '邮箱',
                                           phone       varchar(255) default null comment '电话',
                                           avatar      varchar(255) DEFAULT NULL COMMENT '头像',
    bio         varchar(255) DEFAULT NULL COMMENT '个人简介',
    create_time timestamp default current_timestamp comment '创建时间',
    update_time timestamp default current_timestamp on update current_timestamp comment '更新时间'
    ) comment ='用户资料表';

INSERT INTO user_profile (id, user_id, nickname, email, phone)
VALUES (1, 1, '超级管理员', 'admin@example.com', '13800000001'),
       (2, 2, '张三', 'zhangsan@example.com', '13800000002'),
       (3, 3, '李四', 'lisi@example.com', '13800000003');

create table if not exists user_restrict
(
    id bigint primary key comment '主键id',
    user_id bigint not null comment '关联用户id',
    restrict_request bigint not null comment '请求限制次数',
    window_second bigint not null comment '一段限制时间',
    time_unit VARCHAR(20) NOT NULL DEFAULT 'SECONDS',
    unique key uk_user_id (user_id)
) comment = '请求限流配置表';

INSERT INTO user_restrict (id, user_id, restrict_request,window_second,time_unit)
    VALUE (1, 1, 100, 60,'SECONDS');


CREATE TABLE IF NOT EXISTS user_social(
                             id BIGINT PRIMARY KEY AUTO_INCREMENT,
                             user_id BIGINT NOT NULL,
                             provider VARCHAR(20) NOT NULL,          -- 'github'，以后接别的平台也用这张表
                             provider_uid VARCHAR(64) NOT NULL,      -- GitHub 的数字 id，永不变
                             provider_login VARCHAR(100),            -- GitHub 用户名，仅用于展示，会变
                             created_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                             UNIQUE KEY uk_provider_uid (provider, provider_uid),   -- 一个 GitHub 只能绑一个用户
                             UNIQUE KEY uk_user_provider (user_id, provider)        -- 一个用户只能绑一个 GitHub
) comment = '用户第三方平台身份绑定表';

create table if not exists goods
(
    id             bigint primary key auto_increment comment '商品主键id',
    name           varchar(255)   not null comment '商品名称',
    price          decimal(10, 2) not null comment '商品价格',
    image          varchar(255)   default null comment '商品图片',
    seller_user_id bigint         not null comment '卖家用户id',
    description    varchar(1000)  default null comment '商品简介',
    create_time    timestamp      default current_timestamp comment '创建时间',
    update_time    timestamp      default current_timestamp on update current_timestamp comment '更新时间',
    key idx_seller_user_id (seller_user_id)
) comment = '商品表';

-- 商品演示数据：卖家来自 user 表 id 1~3；image 为 MinIO 对象名，需上传到 bucket 的 goods/ 目录
INSERT INTO goods (id, name, price, image, seller_user_id, description, create_time)
VALUES (1, '手冲咖啡壶套装', 129.00, 'goods/01-coffee-kettle.jpg', 2, '含滤杯、分享壶与滤纸，九成新，冲煮稳定。', date_sub(now(), interval 1170 minute)),
       (2, '无线蓝牙耳机', 199.00, 'goods/02-wireless-earbuds.jpg', 3, '半入耳式，续航 24 小时，附充电盒。', date_sub(now(), interval 1140 minute)),
       (3, '复古机械键盘', 349.00, 'goods/03-mechanical-keyboard.jpg', 2, '87 键青轴，键帽无磨损，带原包装。', date_sub(now(), interval 1110 minute)),
       (4, '便携榨汁杯', 59.90, 'goods/04-juicer-cup.jpg', 1, '350ml，USB 充电，一键启动，随身携带。', date_sub(now(), interval 1080 minute)),
       (5, '亚麻四件套', 269.00, 'goods/05-linen-bedding.jpg', 3, '1.8m 床适用，浅灰色，水洗亚麻更柔软。', date_sub(now(), interval 1050 minute)),
       (6, '护眼台灯', 89.00, 'goods/06-desk-lamp.jpg', 2, '三档色温，无频闪，灯臂角度可调。', date_sub(now(), interval 1020 minute)),
       (7, '加厚帆布托特包', 45.00, 'goods/07-tote-bag.jpg', 1, '大容量，可装 14 寸电脑，肩带加固。', date_sub(now(), interval 990 minute)),
       (8, '316 不锈钢保温杯', 69.00, 'goods/08-thermos.jpg', 3, '500ml，24 小时保温，杯口不烫嘴。', date_sub(now(), interval 960 minute)),
       (9, '手作陶瓷马克杯', 28.00, 'goods/09-ceramic-mug.jpg', 2, '粗陶质感，350ml，每只纹理略有不同。', date_sub(now(), interval 930 minute)),
       (10, '香薰蜡烛', 39.90, 'goods/10-scented-candle.jpg', 1, '雪松木质调，燃烧约 40 小时。', date_sub(now(), interval 900 minute)),
       (11, '桌面收纳盒', 32.00, 'goods/11-desk-organizer.jpg', 3, '三层抽屉，磨砂白，适合文具与小物。', date_sub(now(), interval 870 minute)),
       (12, '记忆棉靠垫', 49.00, 'goods/12-memory-cushion.jpg', 2, '人体工学腰靠，外套可拆洗。', date_sub(now(), interval 840 minute)),
       (13, '复古胶片相机', 680.00, 'goods/13-film-camera.jpg', 1, '35mm 全自动，已测试出片正常，附背带。', date_sub(now(), interval 810 minute)),
       (14, '便携蓝牙音箱', 159.00, 'goods/14-bluetooth-speaker.jpg', 3, 'IPX7 防水，续航 12 小时，户外可用。', date_sub(now(), interval 780 minute)),
       (15, '折叠露营椅', 119.00, 'goods/15-camping-chair.jpg', 2, '承重 120kg，附收纳袋，展开即用。', date_sub(now(), interval 750 minute)),
       (16, '户外野餐垫', 79.00, 'goods/16-picnic-mat.jpg', 1, '200×200cm，防潮底层，可机洗。', date_sub(now(), interval 720 minute)),
       (17, '不锈钢炒锅', 139.00, 'goods/17-wok.jpg', 3, '32cm 复合底，电磁炉与明火通用。', date_sub(now(), interval 690 minute)),
       (18, '日式餐具四件套', 99.00, 'goods/18-tableware-set.jpg', 2, '釉下彩工艺，可进微波炉与洗碗机。', date_sub(now(), interval 660 minute)),
       (19, '声波电动牙刷', 129.00, 'goods/19-electric-toothbrush.jpg', 1, '五档模式，含 3 个替换刷头。', date_sub(now(), interval 630 minute)),
       (20, '折叠吹风机', 149.00, 'goods/20-hair-dryer.jpg', 3, '1600W，恒温护发，出差可折叠。', date_sub(now(), interval 600 minute)),
       (21, '运动水壶', 42.00, 'goods/21-sports-bottle.jpg', 2, '750ml，弹盖设计，单手可开。', date_sub(now(), interval 570 minute)),
       (22, '加厚瑜伽垫', 89.00, 'goods/22-yoga-mat.jpg', 1, '8mm 加厚，防滑纹理，附背带。', date_sub(now(), interval 540 minute)),
       (23, '竞速跳绳', 25.00, 'goods/23-jump-rope.jpg', 3, '长度可调，轴承顺滑，附收纳袋。', date_sub(now(), interval 510 minute)),
       (24, '防泼水双肩包', 139.00, 'goods/24-backpack.jpg', 2, '15.6 寸电脑仓，通勤出差都合适。', date_sub(now(), interval 480 minute)),
       (25, '羊毛围巾', 159.00, 'goods/25-wool-scarf.jpg', 1, '100% 羊毛，燕麦色，柔软不扎。', date_sub(now(), interval 450 minute)),
       (26, '纯棉针织衫', 189.00, 'goods/26-knitwear.jpg', 3, '米白色 M 码，仅试穿，无起球。', date_sub(now(), interval 420 minute)),
       (27, '德训鞋', 299.00, 'goods/27-sneakers.jpg', 2, '42 码，白灰配色，鞋底磨损轻微。', date_sub(now(), interval 390 minute)),
       (28, '头层牛皮卡包', 59.00, 'goods/28-card-holder.jpg', 1, '可放 6 张卡，做工扎实。', date_sub(now(), interval 360 minute)),
       (29, 'A5 笔记本套装', 36.00, 'goods/29-notebook-set.jpg', 3, '三本装，80g 道林纸，书写顺滑。', date_sub(now(), interval 330 minute)),
       (30, '钢笔礼盒', 128.00, 'goods/30-fountain-pen.jpg', 2, '明尖 0.5mm，附墨囊与礼盒。', date_sub(now(), interval 300 minute)),
       (31, '手账胶带十卷装', 24.00, 'goods/31-washi-tape.jpg', 1, '复古花纹，撕取顺滑，不伤纸。', date_sub(now(), interval 270 minute)),
       (32, '可撕桌面日历', 18.00, 'goods/32-desk-calendar.jpg', 3, '2026 全年，一日一页，可撕式。', date_sub(now(), interval 240 minute)),
       (33, '静音蓝牙鼠标', 79.00, 'goods/33-bluetooth-mouse.jpg', 2, '按键静音，可同时连接三台设备。', date_sub(now(), interval 210 minute)),
       (34, '铝合金手机支架', 22.00, 'goods/34-phone-stand.jpg', 1, '可折叠，角度可调，桌面稳固。', date_sub(now(), interval 180 minute)),
       (35, '65W 氮化镓充电器', 99.00, 'goods/35-charger.jpg', 3, '双 C 口，可同时给手机与笔记本充电。', date_sub(now(), interval 150 minute)),
       (36, '车载香片六片装', 29.00, 'goods/36-car-freshener.jpg', 2, '海洋调，香味清淡不刺鼻。', date_sub(now(), interval 120 minute)),
       (37, '三折自动伞', 45.00, 'goods/37-umbrella.jpg', 1, '自动开合，防紫外线，晴雨两用。', date_sub(now(), interval 90 minute)),
       (38, '陶瓷花盆三只装', 39.00, 'goods/38-plant-pots.jpg', 3, '附托盘，适合多肉与小绿植。', date_sub(now(), interval 60 minute)),
       (39, '宠物不锈钢双碗', 33.00, 'goods/39-pet-bowl.jpg', 2, '防滑底座，可拆洗，猫狗通用。', date_sub(now(), interval 30 minute)),
       (40, '儿童益智积木', 89.00, 'goods/40-building-blocks.jpg', 1, '120 粒装，水性漆，边角打磨圆润。', now());