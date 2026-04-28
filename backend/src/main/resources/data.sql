-- 创建数据库
CREATE DATABASE IF NOT EXISTS movie_review DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE movie_review;

-- 插入管理员用户 (密码: admin123)
INSERT INTO users (username, password, email, role, created_at, updated_at)
SELECT 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', 'admin@movie.com', 'ADMIN', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

-- 插入一些测试电影数据
INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '肖申克的救赎', '一场谋杀案使银行家安迪蒙冤入狱，谋杀妻子及其情人的指控将囚禁他终生。在肖申克监狱的首次现身就让监狱大哥瑞德对他另眼相看。', '弗兰克·德拉邦特', '蒂姆·罗宾斯,摩根·弗里曼', '剧情,犯罪', '美国', '1994-09-10', 142, true, 9.7, 1250, 8900, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '肖申克的救赎');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '霸王别姬', '段小楼与程蝶衣是一对打小一起长大的师兄弟，两人一个演生，一个饰旦，一向配合天衣无缝，尤其一出霸王别姬，更是誉满京城。', '陈凯歌', '张国荣,张丰毅,巩俐', '剧情,爱情', '中国大陆,中国香港', '1993-01-01', 171, true, 9.6, 980, 7500, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '霸王别姬');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '阿甘正传', '阿甘于二战结束后不久出生在美国南方阿拉巴马州一个闭塞的小镇，他智商只有75，然而他的妈妈是一个性格坚强的女性。', '罗伯特·泽米吉斯', '汤姆·汉克斯,罗宾·怀特', '剧情,爱情', '美国', '1994-06-23', 142, true, 9.5, 1100, 8200, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '阿甘正传');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '泰坦尼克号', '1912年4月10日，号称世界工业史上的奇迹的豪华客轮泰坦尼克号开始了自己的处女航，从英国的南安普顿出发驶往美国纽约。', '詹姆斯·卡梅隆', '莱昂纳多·迪卡普里奥,凯特·温丝莱特', '剧情,爱情,灾难', '美国', '1997-12-19', 194, true, 9.4, 1500, 12000, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '泰坦尼克号');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '千与千寻', '千寻和爸爸妈妈一同驱车前往新家，在郊外的小路上不慎进入了神秘的隧道——他们去到了另外一个诡异世界—一个中世纪的小镇。', '宫崎骏', '柊瑠美,入野自由', '动画,奇幻,冒险', '日本', '2001-07-20', 125, true, 9.3, 1800, 15000, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '千与千寻');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '星际穿越', '在不远的未来，随着地球自然环境的恶化，人类面临着无法生存的威胁。这时科学家们在土星附近发现了一个虫洞出口，通往遥远的银河系。', '克里斯托弗·诺兰', '马修·麦康纳,安妮·海瑟薇', '科幻,冒险,剧情', '美国,英国,加拿大', '2014-11-07', 169, true, 9.3, 1300, 10000, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '星际穿越');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '盗梦空间', '道姆·柯布是一位经验老道的窃贼，他在这一行中算得上是最厉害的，因为他能够潜入人们精神最为脆弱的梦境中，窃取潜意识中有价值的秘密。', '克里斯托弗·诺兰', '莱昂纳多·迪卡普里奥,约瑟夫·高登-莱维特', '科幻,悬疑,冒险', '美国,英国', '2010-07-16', 148, true, 9.2, 1400, 11000, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '盗梦空间');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '楚门的世界', '楚门从小到大一直生活在一座叫桃源岛的小城（实际上是一座巨大的摄影棚），他是这座小城里的一家保险公司的经纪人。', '彼得·威尔', '金·凯瑞,劳拉·琳妮', '剧情,科幻', '美国', '1998-06-05', 103, true, 9.1, 950, 7800, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '楚门的世界');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '疯狂动物城', '故事发生在一个所有动物和平共处的动物城市，兔子朱迪从小就梦想能成为动物城市的警察，尽管身边的所有人都觉得兔子不可能当上警察。', '拜伦·霍华德,瑞奇·摩尔', '金妮弗·古德温,杰森·贝特曼', '动画,冒险,喜剧', '美国', '2016-03-04', 109, true, 9.2, 1200, 9500, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '疯狂动物城');

INSERT INTO movies (title, description, director, actors, genre, region, release_date, duration, is_active, average_rating, rating_count, view_count, created_at, updated_at)
SELECT '无间道', '1991年，18岁的三合会会员刘建明听从大哥韩琛的指示进入警校学习，成为警方卧底。而同时警校中的另一名学生陈永仁，受警方安排表面上将其强迫退学。', '刘伟强,麦兆辉', '刘德华,梁朝伟', '剧情,犯罪,悬疑', '中国香港', '2002-12-12', 101, true, 9.2, 850, 6800, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title = '无间道');
