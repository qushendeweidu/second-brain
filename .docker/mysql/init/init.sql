create database if not exists second_brain;

use second_brain;

create table if not exists user
(
    id          bigint primary key comment '主键id',
    username    varchar(255) not null comment '用户名',
    password    varchar(255) not null comment '密码',
    status      tinyint   default 1 comment '用户状态 1:正常 0:禁用',
    deleted     bigint    not null default 0 comment '逻辑删除标记 0:未删除 删除时写入主键id',
    create_time timestamp default current_timestamp comment '创建时间',
    update_time timestamp default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_username (username, deleted)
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
    roles       JSON      DEFAULT NULL COMMENT '角色字段列表',
    permissions JSON      DEFAULT NULL COMMENT '权限字段列表',
    deleted     bigint    not null default 0 comment '逻辑删除标记 0:未删除 删除时写入主键id',
    create_time timestamp default current_timestamp comment '创建时间',
    update_time timestamp default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_user_id (user_id, deleted)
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


create table if not exists user_profile
(
    id          bigint primary key comment '主键id',
    user_id     bigint not null comment '用户id',
    nickname    varchar(255) default null comment '用户昵称',
    email       varchar(255) default null comment '邮箱',
    phone       varchar(255) default null comment '电话',
    avatar      varchar(255) DEFAULT NULL COMMENT '头像',
    bio         varchar(255) DEFAULT NULL COMMENT '个人简介',
    address     JSON         DEFAULT NULL COMMENT '地址列表',
    deleted     bigint       not null default 0 comment '逻辑删除标记 0:未删除 删除时写入主键id',
    create_time timestamp    default current_timestamp comment '创建时间',
    update_time timestamp    default current_timestamp on update current_timestamp comment '更新时间',
    unique key uk_user_id (user_id, deleted)
) comment ='用户资料表';

INSERT INTO user_profile (id, user_id, nickname, email, phone, address)
VALUES (1, 1, '超级管理员', 'admin@example.com', '13800000001',
        JSON_ARRAY('北京市朝阳区望京街道 1 号', '北京市海淀区中关村大街 2 号')),
       (2, 2, '张三', 'zhangsan@example.com', '13800000002',
        JSON_ARRAY('上海市浦东新区世纪大道 3 号')),
       (3, 3, '李四', 'lisi@example.com', '13800000003',
        JSON_ARRAY('广州市天河区体育西路 4 号'));

create table if not exists user_restrict
(
    id               bigint primary key comment '主键id',
    user_id          bigint      not null comment '关联用户id',
    restrict_request bigint      not null comment '请求限制次数',
    window_second    bigint      not null comment '一段限制时间',
    time_unit        VARCHAR(20) NOT NULL DEFAULT 'SECONDS',
    deleted          bigint      not null default 0 comment '逻辑删除标记 0:未删除 删除时写入主键id',
    unique key uk_user_id (user_id, deleted)
) comment = '请求限流配置表';

INSERT INTO user_restrict (id, user_id, restrict_request, window_second, time_unit)
    VALUE (1, 1, 100, 60, 'SECONDS');


CREATE TABLE IF NOT EXISTS user_social
(
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id        BIGINT      NOT NULL,
    provider       VARCHAR(20) NOT NULL,                 -- 'github'，以后接别的平台也用这张表
    provider_uid   VARCHAR(64) NOT NULL,                 -- GitHub 的数字 id，永不变
    provider_login VARCHAR(100),                         -- GitHub 用户名，仅用于展示，会变
    deleted        BIGINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记 0:未删除 删除时写入主键id',
    created_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_provider_uid (provider, provider_uid, deleted), -- 一个 GitHub 只能绑一个用户
    UNIQUE KEY uk_user_provider (user_id, provider, deleted)      -- 一个用户只能绑一个 GitHub
) comment = '用户第三方平台身份绑定表';

create table if not exists goods
(
    id             bigint primary key auto_increment comment '商品主键id',
    name           varchar(255)   not null comment '商品名称',
    price          decimal(10, 2) not null comment '商品价格',
    stock          int            not null default 0 comment '剩余库存数量',
    image          varchar(255)  default null comment '商品图片',
    seller_user_id bigint         not null comment '卖家用户id',
    description    varchar(1000) default null comment '商品简介',
    status         tinyint        not null default 1 comment '商品状态 1:上架 0:下架',
    deleted        bigint         not null default 0 comment '逻辑删除标记 0:未删除 删除时写入主键id',
    create_time    timestamp     default current_timestamp comment '创建时间',
    update_time    timestamp     default current_timestamp on update current_timestamp comment '更新时间',
    key idx_seller_user_id (seller_user_id)
) comment = '商品表';

-- 商品演示数据：一行代表一类商品，stock 为剩余库存，status 1 上架 0 下架；image 为前端上传后 MinIO 返回的对象名
INSERT INTO goods (id, name, price, stock, image, seller_user_id, description, status, create_time)
VALUES (1, '手冲咖啡壶套装', 129.00, 6, '2026/11/27/9f270db400864796a30e21dc25ee43fa.jpg', 2,
        '含滤杯、分享壶与滤纸，九成新，冲煮稳定。', 1, date_sub(now(), interval 1170 minute)),
       (2, '无线蓝牙耳机', 199.00, 12, '2026/11/27/f70cf9859dd14c8cbd59f7702ebb05e9.jpg', 3,
        '半入耳式，续航 24 小时，附充电盒。', 1, date_sub(now(), interval 1140 minute)),
       (3, '复古机械键盘', 349.00, 4, '2026/11/27/b5ab8bf3086147818ddf3d8fd2f7ae72.jpg', 2,
        '87 键青轴，键帽无磨损，带原包装。', 1, date_sub(now(), interval 1110 minute)),
       (4, '便携榨汁杯', 59.90, 9, '2026/11/27/6bc362058ace4a29963f3e53c88493ff.jpg', 1,
        '350ml，USB 充电，一键启动，随身携带。', 1, date_sub(now(), interval 1080 minute)),
       (5, '亚麻四件套', 269.00, 3, '2026/11/27/a0d9d070bd3b49c18caf9106ce582bff.jpg', 3,
        '1.8m 床适用，浅灰色，水洗亚麻更柔软。', 1, date_sub(now(), interval 1050 minute)),
       (6, '护眼台灯', 89.00, 15, '2026/11/27/612a79a2a6334ab99fe502974a234dd6.jpg', 2, '三档色温，无频闪，灯臂角度可调。', 1,
        date_sub(now(), interval 1020 minute)),
       (7, '加厚帆布托特包', 45.00, 20, '2026/11/27/67437339e83b4a5e8eadc1b1482764a6.jpg', 1,
        '大容量，可装 14 寸电脑，肩带加固。', 1, date_sub(now(), interval 990 minute)),
       (8, '316 不锈钢保温杯', 69.00, 8, '2026/11/27/b9cfa727e27044be80530226497952de.jpg', 3,
        '500ml，24 小时保温，杯口不烫嘴。', 1, date_sub(now(), interval 960 minute)),
       (9, '手作陶瓷马克杯', 28.00, 11, '2026/11/27/f9470685cbc64fb5a7c462bc9f13117d.jpg', 2,
        '粗陶质感，350ml，每只纹理略有不同。', 1, date_sub(now(), interval 930 minute)),
       (10, '香薰蜡烛', 39.90, 7, '2026/11/27/e0bef7787fc844dfa6685ee370c5673a.jpg', 1, '雪松木质调，燃烧约 40 小时。', 1,
        date_sub(now(), interval 900 minute)),
       (11, '桌面收纳盒', 32.00, 5, '2026/11/27/a9dd056572cb43bcb6071fdbae860a24.jpg', 3,
        '三层抽屉，磨砂白，适合文具与小物。', 1, date_sub(now(), interval 870 minute)),
       (12, '记忆棉靠垫', 49.00, 10, '2026/11/27/06928665a99341be9e47d0833e9c15a1.jpg', 2, '人体工学腰靠，外套可拆洗。', 1,
        date_sub(now(), interval 840 minute)),
       (13, '复古胶片相机', 680.00, 2, '2026/11/27/02ac25d6ea6b493d9a399f2ea6b61dc7.jpg', 1,
        '35mm 全自动，已测试出片正常，附背带。', 1, date_sub(now(), interval 810 minute)),
       (14, '便携蓝牙音箱', 159.00, 6, '2026/11/27/33e08ee96eeb4302b2194103b6ae303e.jpg', 3,
        'IPX7 防水，续航 12 小时，户外可用。', 1, date_sub(now(), interval 780 minute)),
       (15, '折叠露营椅', 119.00, 8, '2026/11/27/637e404713cc44498dd16f14216998cc.jpg', 2, '承重 120kg，附收纳袋，展开即用。', 1,
        date_sub(now(), interval 750 minute)),
       (16, '户外野餐垫', 79.00, 14, '2026/11/27/cdcd318d1c504609895f404e2cee8f1c.jpg', 1, '200×200cm，防潮底层，可机洗。', 1,
        date_sub(now(), interval 720 minute)),
       (17, '不锈钢炒锅', 139.00, 4, '2026/11/27/d19b193b46014d75ae21584c062b14bb.jpg', 3, '32cm 复合底，电磁炉与明火通用。', 1,
        date_sub(now(), interval 690 minute)),
       (18, '日式餐具四件套', 99.00, 9, '2026/11/27/a8cb98bcdff14cbc976759acb9b76caa.jpg', 2,
        '釉下彩工艺，可进微波炉与洗碗机。', 1, date_sub(now(), interval 660 minute)),
       (19, '声波电动牙刷', 129.00, 7, '2026/11/27/cddcbfbc90984688bf1ea58b49fedfe5.jpg', 1, '五档模式，含 3 个替换刷头。', 1,
        date_sub(now(), interval 630 minute)),
       (20, '折叠吹风机', 149.00, 5, '2026/11/27/1c98308a14f24150b166f7045b93ff23.jpg', 3, '1600W，恒温护发，出差可折叠。', 1,
        date_sub(now(), interval 600 minute)),
       (21, '运动水壶', 42.00, 16, '2026/11/27/45a88fe767ca41c2b9e6743f53a24053.jpg', 2, '750ml，弹盖设计，单手可开。', 1,
        date_sub(now(), interval 570 minute)),
       (22, '加厚瑜伽垫', 89.00, 10, '2026/11/27/84b22bcafc304fe0879eb04c5b39d24b.jpg', 1, '8mm 加厚，防滑纹理，附背带。', 1,
        date_sub(now(), interval 540 minute)),
       (23, '竞速跳绳', 25.00, 22, '2026/11/27/9ead78f82ae04c66a75d3daf19904b0c.jpg', 3, '长度可调，轴承顺滑，附收纳袋。', 1,
        date_sub(now(), interval 510 minute)),
       (24, '防泼水双肩包', 139.00, 6, '2026/11/27/c61d62804d7648c8ac046bc8498052ca.jpg', 2,
        '15.6 寸电脑仓，通勤出差都合适。', 1, date_sub(now(), interval 480 minute)),
       (25, '羊毛围巾', 159.00, 3, '2026/11/27/e32be0bedcb94c78ab572039c107a82b.jpg', 1, '100% 羊毛，燕麦色，柔软不扎。', 1,
        date_sub(now(), interval 450 minute)),
       (26, '纯棉针织衫', 189.00, 5, '2026/11/27/49ce5300e46043bbb1238e22de04e855.jpg', 3, '米白色 M 码，仅试穿，无起球。', 1,
        date_sub(now(), interval 420 minute)),
       (27, '德训鞋', 299.00, 4, '2026/11/27/8e7d835f0c014890bae67e6a5f7fc2af.jpg', 2, '42 码，白灰配色，鞋底磨损轻微。', 1,
        date_sub(now(), interval 390 minute)),
       (28, '头层牛皮卡包', 59.00, 9, '2026/11/27/2e00292469494796ac72062fb7b810f4.jpg', 1, '可放 6 张卡，做工扎实。', 1,
        date_sub(now(), interval 360 minute)),
       (29, 'A5 笔记本套装', 36.00, 18, '2026/11/27/e1a10a100b904f83ace0697a3bf8c872.jpg', 3, '三本装，80g 道林纸，书写顺滑。', 1,
        date_sub(now(), interval 330 minute)),
       (30, '钢笔礼盒', 128.00, 7, '2026/11/27/0a643b487e0d449fa8fcb2b5760523f7.jpg', 2, '明尖 0.5mm，附墨囊与礼盒。', 1,
        date_sub(now(), interval 300 minute)),
       (31, '手账胶带十卷装', 24.00, 12, '2026/11/27/81f60b6e1ecd4911aca014935d166d78.jpg', 1, '复古花纹，撕取顺滑，不伤纸。', 1,
        date_sub(now(), interval 270 minute)),
       (32, '可撕桌面日历', 18.00, 0, '2026/11/27/d234fc4ff5784e6691fee18dd128ebd8.jpg', 3, '2026 全年，一日一页，可撕式。', 1,
        date_sub(now(), interval 240 minute)),
       (33, '静音蓝牙鼠标', 79.00, 8, '2026/11/27/c339ac2228bb45b6918c9e7fa9b6c6ce.jpg', 2, '按键静音，可同时连接三台设备。', 1,
        date_sub(now(), interval 210 minute)),
       (34, '铝合金手机支架', 22.00, 15, '2026/11/27/b56ab3b206474956be4db04a0f0af0ad.jpg', 1, '可折叠，角度可调，桌面稳固。', 1,
        date_sub(now(), interval 180 minute)),
       (35, '65W 氮化镓充电器', 99.00, 6, '2026/11/27/9327affb619d4cc2abff3f2df671c507.jpg', 3,
        '双 C 口，可同时给手机与笔记本充电。', 1, date_sub(now(), interval 150 minute)),
       (36, '车载香片六片装', 29.00, 20, '2026/11/27/e3831ac1e0c64a9e9b6ee705e854b62f.jpg', 2, '海洋调，香味清淡不刺鼻。', 1,
        date_sub(now(), interval 120 minute)),
       (37, '三折自动伞', 45.00, 10, '2026/11/27/2a11ee74938c4d75ac720fd5967a4da0.jpg', 1, '自动开合，防紫外线，晴雨两用。', 1,
        date_sub(now(), interval 90 minute)),
       (38, '陶瓷花盆三只装', 39.00, 5, '2026/11/27/52160bddf1a04ee3bf57e63445e00680.jpg', 3, '附托盘，适合多肉与小绿植。', 0,
        date_sub(now(), interval 60 minute)),
       (39, '宠物不锈钢双碗', 33.00, 7, '2026/11/27/42b99833973e42c09dbd4fad233c0f8b.jpg', 2, '防滑底座，可拆洗，猫狗通用。', 1,
        date_sub(now(), interval 30 minute)),
       (40, '儿童益智积木', 89.00, 9, '2026/11/27/a6e5d4d47abc46c482085feff98ba0db.jpg', 1,
        '120 粒装，水性漆，边角打磨圆润。', 1, now());


create table if not exists goods_binding_message
(
    id                bigint primary key auto_increment comment '主键',
    goods_id          bigint         not null comment '商品id',
    quantity          int            not null default 1 comment '购买数量',
    unit_price        decimal(10, 2) not null comment '成交单价快照',
    purchaser_address varchar(255) comment '买家地址',
    seller_address    varchar(255) comment '卖家地址',
    purchaser_user_id bigint comment '买家用户id',
    seller_user_id    bigint comment '卖家用户id',
    goods_status      tinyint        default 0 comment '交易状态 0:待付款 1:已完成 2:已取消',
    deleted           bigint         not null default 0 comment '逻辑删除标记 0:未删除 删除时写入主键id',
    create_time       timestamp      default current_timestamp comment '创建时间',
    update_time       timestamp      default current_timestamp on update current_timestamp comment '更新时间',
    key idx_goods_id (goods_id),
    key gk_purchaser_user_id (purchaser_user_id),
    key gk_seller_user_id(seller_user_id)
) comment = '商品交易记录表';

-- 商品交易记录演示数据：同一商品可对应多条交易；goods_status 0 待付款、1 已完成、2 已取消
INSERT INTO goods_binding_message (id, goods_id, quantity, unit_price, purchaser_address, seller_address,
                                   purchaser_user_id, seller_user_id, goods_status, create_time)
VALUES (1, 1, 1, 129.00, '上海市浦东新区世纪大道 3 号', '北京市海淀区中关村大街 2 号', 3, 2, 1,
        date_sub(now(), interval 600 minute)),
       (2, 4, 1, 59.90, '广州市天河区体育西路 4 号', '北京市朝阳区望京街道 1 号', 2, 1, 1,
        date_sub(now(), interval 480 minute)),
       (3, 7, 1, 45.00, NULL, '北京市朝阳区望京街道 1 号', NULL, 1, 0, date_sub(now(), interval 360 minute)),
       (4, 22, 1, 89.00, '北京市海淀区中关村大街 2 号', '北京市朝阳区望京街道 1 号', 2, 1, 2,
        date_sub(now(), interval 240 minute)),
       (5, 38, 1, 39.00, NULL, '广州市天河区体育西路 4 号', NULL, 3, 0, date_sub(now(), interval 120 minute)),
       (6, 1, 2, 129.00, '广州市天河区体育西路 4 号', '北京市海淀区中关村大街 2 号', 3, 2, 2,
        date_sub(now(), interval 700 minute));




