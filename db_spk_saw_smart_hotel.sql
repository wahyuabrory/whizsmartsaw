-- 1. Setup Database
CREATE DATABASE IF NOT EXISTS `db_spk_saw_smart_hotel`;
USE `db_spk_saw_smart_hotel`;

-- 2. Hapus Tabel (Urutan terbalik dari relasi)
DROP TABLE IF EXISTS `detail_smart`;
DROP TABLE IF EXISTS `detail_saw`;
DROP TABLE IF EXISTS `hasil_smart`;
DROP TABLE IF EXISTS `hasil_saw`;
DROP TABLE IF EXISTS `nilai`;
DROP TABLE IF EXISTS `sub_kriteria`;
DROP TABLE IF EXISTS `kriteria`;
DROP TABLE IF EXISTS `alternatif`;
DROP TABLE IF EXISTS `user`;

-- 3. Pembuatan Tabel (Urutan parent ke child)

CREATE TABLE `alternatif` (
  `id_alternatif` INT NOT NULL AUTO_INCREMENT,
  `kode_alternatif` VARCHAR(10) NOT NULL,
  `nama` VARCHAR(100) NOT NULL,
  `kontak` VARCHAR(50) DEFAULT NULL,
  `alamat` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id_alternatif`)
);

CREATE TABLE `kriteria` (
  `id_kriteria` INT NOT NULL AUTO_INCREMENT,
  `kode_kriteria` VARCHAR(10) NOT NULL,
  `nama_kriteria` VARCHAR(100) NOT NULL,
  `bobot` DECIMAL(5,2) NOT NULL,
  `sifat` ENUM('Benefit','Cost') NOT NULL,
  PRIMARY KEY (`id_kriteria`)
);

CREATE TABLE `sub_kriteria` (
  `id_sub_kriteria` INT NOT NULL AUTO_INCREMENT,
  `id_kriteria` INT NOT NULL,
  `nama_sub_kriteria` VARCHAR(100) NOT NULL,
  `nilai` DECIMAL(5,2) NOT NULL,
  PRIMARY KEY (`id_sub_kriteria`),
  FOREIGN KEY (`id_kriteria`) REFERENCES `kriteria` (`id_kriteria`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `nilai` (
  `id_nilai` INT NOT NULL AUTO_INCREMENT,
  `id_alternatif` INT NOT NULL,
  `id_kriteria` INT NOT NULL,
  `id_sub_kriteria` INT NOT NULL,
  PRIMARY KEY (`id_nilai`),
  UNIQUE KEY `idx_alt_kriteria` (`id_alternatif`,`id_kriteria`),
  FOREIGN KEY (`id_alternatif`) REFERENCES `alternatif` (`id_alternatif`) ON DELETE CASCADE ON UPDATE CASCADE,
  FOREIGN KEY (`id_kriteria`) REFERENCES `kriteria` (`id_kriteria`) ON DELETE CASCADE ON UPDATE CASCADE,
  FOREIGN KEY (`id_sub_kriteria`) REFERENCES `sub_kriteria` (`id_sub_kriteria`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `hasil_saw` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `id_alternatif` INT NOT NULL,
  `nilai_preferensi` DECIMAL(10,4) DEFAULT NULL,
  `ranking` INT DEFAULT NULL,
  `tingkat_kepuasan` VARCHAR(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  FOREIGN KEY (`id_alternatif`) REFERENCES `alternatif` (`id_alternatif`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `detail_saw` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `id_alternatif` INT NOT NULL,
  `id_kriteria` INT NOT NULL,
  `nilai_awal` DECIMAL(10,4) DEFAULT NULL,
  `nilai_normalisasi` DECIMAL(10,4) DEFAULT NULL,
  `nilai_preferensi` DECIMAL(10,4) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_detail_saw` (`id_alternatif`,`id_kriteria`),
  FOREIGN KEY (`id_alternatif`) REFERENCES `alternatif` (`id_alternatif`) ON DELETE CASCADE ON UPDATE CASCADE,
  FOREIGN KEY (`id_kriteria`) REFERENCES `kriteria` (`id_kriteria`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `hasil_smart` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `id_alternatif` INT NOT NULL,
  `nilai_preferensi` DECIMAL(10,4) DEFAULT NULL,
  `ranking` INT DEFAULT NULL,
  `tingkat_kepuasan` VARCHAR(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  FOREIGN KEY (`id_alternatif`) REFERENCES `alternatif` (`id_alternatif`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `detail_smart` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `id_alternatif` INT NOT NULL,
  `id_kriteria` INT NOT NULL,
  `nilai_awal` DECIMAL(10,4) DEFAULT NULL,
  `nilai_utility` DECIMAL(10,4) DEFAULT NULL,
  `nilai_preferensi` DECIMAL(10,4) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_detail_smart` (`id_alternatif`,`id_kriteria`),
  FOREIGN KEY (`id_alternatif`) REFERENCES `alternatif` (`id_alternatif`) ON DELETE CASCADE ON UPDATE CASCADE,
  FOREIGN KEY (`id_kriteria`) REFERENCES `kriteria` (`id_kriteria`) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE `user` (
  `id_user` INT NOT NULL AUTO_INCREMENT,
  `nama` VARCHAR(100) NOT NULL,
  `email` VARCHAR(100) NOT NULL,
  `username` VARCHAR(50) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `role` VARCHAR(30) NOT NULL,
  PRIMARY KEY (`id_user`)
);

-- 4. Data
INSERT INTO `alternatif` VALUES (1,'A1','Budi Santoso','081234567890','Jl. Merdeka No. 1'),(2,'A2','Siti Aminah','085712345678','Jl. Sudirman No. 5'),(3,'A3','Andi Wijaya','081398765432','Jl. Diponegoro No. 10'),(4,'A4','Dewi Lestari','089655443322','Jl. Gajah Mada No. 2'),(5,'A5','Fajar Ramadhan','082166778899','Jl. Ahmad Yani No. 8');
INSERT INTO `kriteria` VALUES (1,'C1','Lokasi',20.00,'Benefit'),(2,'C2','Pelayanan',25.00,'Benefit'),(3,'C3','Harga',15.00,'Cost'),(4,'C4','Kebersihan',15.00,'Benefit'),(5,'C5','Fasilitas',10.00,'Benefit'),(6,'C6','Kenyamanan',15.00,'Benefit');
INSERT INTO `sub_kriteria` VALUES (1,1,'Sangat Strategis',5.00),(2,1,'Strategis',4.00),(3,1,'Cukup Strategis',3.00),(4,1,'Kurang Strategis',2.00),(5,1,'Tidak Strategis',1.00),(6,2,'Sangat Baik',5.00),(7,2,'Baik',4.00),(8,2,'Cukup',3.00),(9,2,'Kurang',2.00),(10,2,'Sangat Kurang',1.00),(11,3,'Sangat Murah',1.00),(12,3,'Murah',2.00),(13,3,'Sedang',3.00),(14,3,'Mahal',4.00),(15,3,'Sangat Mahal',5.00),(16,4,'Sangat Bersih',5.00),(17,4,'Bersih',4.00),(18,4,'Cukup Bersih',3.00),(19,4,'Kurang Bersih',2.00),(20,4,'Kotor',1.00),(21,5,'Sangat Lengkap',5.00),(22,5,'Lengkap',4.00),(23,5,'Cukup Lengkap',3.00),(24,5,'Kurang Lengkap',2.00),(25,5,'Tidak Lengkap',1.00),(26,6,'Sangat Nyaman',5.00),(27,6,'Nyaman',4.00),(28,6,'Cukup Nyaman',3.00),(29,6,'Kurang Nyaman',2.00),(30,6,'Tidak Nyaman',1.00);
INSERT INTO `nilai` VALUES (1,1,1,1),(2,1,2,7),(3,1,3,12),(4,1,4,16),(5,1,5,22),(6,1,6,26),(7,2,1,2),(8,2,2,6),(9,2,3,14),(10,2,4,17),(11,2,5,21),(12,2,6,27),(13,3,1,3),(14,3,2,7),(15,3,3,15),(16,3,4,17),(17,3,5,23),(18,3,6,27),(19,4,1,1),(20,4,2,6),(21,4,3,11),(22,4,4,16),(23,4,5,21),(24,4,6,26),(25,5,1,4),(26,5,2,7),(27,5,3,14),(28,5,4,18),(29,5,5,23),(30,5,6,28);
INSERT INTO `hasil_saw` VALUES (6,4,1.0000,1,'Sangat Puas'),(7,1,0.8550,2,'Sangat Puas'),(8,2,0.7875,3,'Puas'),(9,3,0.6500,4,'Puas'),(10,5,0.5575,5,'Cukup Puas');
INSERT INTO `hasil_smart` VALUES (6,4,1.0000,1,'Sangat Puas'),(7,2,0.6708,2,'Puas'),(8,1,0.6625,3,'Puas'),(9,3,0.2167,4,'Kurang Puas'),(10,5,0.0375,5,'Kurang Puas');
INSERT INTO `detail_saw` VALUES (31,1,1,0.0000,1.0000,0.2000),(32,1,2,0.0000,0.8000,0.2000),(33,1,3,0.0000,0.5000,0.0750),(34,1,4,0.0000,1.0000,0.1500),(35,1,5,0.0000,0.8000,0.0800),(36,1,6,0.0000,1.0000,0.1500),(37,2,1,0.0000,0.8000,0.1600),(38,2,2,0.0000,1.0000,0.2500),(39,2,3,0.0000,0.2500,0.0375),(40,2,4,0.0000,0.8000,0.1200),(41,2,5,0.0000,1.0000,0.1000),(42,2,6,0.0000,0.8000,0.1200),(43,3,1,0.0000,0.6000,0.1200),(44,3,2,0.0000,0.8000,0.2000),(45,3,3,0.0000,0.2000,0.0300),(46,3,4,0.0000,0.8000,0.1200),(47,3,5,0.0000,0.6000,0.0600),(48,3,6,0.0000,0.8000,0.1200),(49,4,1,0.0000,1.0000,0.2000),(50,4,2,0.0000,1.0000,0.2500),(51,4,3,0.0000,1.0000,0.1500),(52,4,4,0.0000,1.0000,0.1500),(53,4,5,0.0000,1.0000,0.1000),(54,4,6,0.0000,1.0000,0.1500),(55,5,1,0.0000,0.4000,0.0800),(56,5,2,0.0000,0.8000,0.2000),(57,5,3,0.0000,0.2500,0.0375),(58,5,4,0.0000,0.6000,0.0900),(59,5,5,0.0000,0.6000,0.0600),(60,5,6,0.0000,0.6000,0.0900);
INSERT INTO `detail_smart` VALUES (31,1,1,5.0000,1.0000,0.2000),(32,1,2,4.0000,0.0000,0.0000),(33,1,3,2.0000,0.7500,0.1125),(34,1,4,5.0000,1.0000,0.1500),(35,1,5,4.0000,0.5000,0.0500),(36,1,6,5.0000,1.0000,0.1500),(37,2,1,4.0000,0.6667,0.1333),(38,2,2,5.0000,1.0000,0.2500),(39,2,3,4.0000,0.2500,0.0375),(40,2,4,4.0000,0.5000,0.0750),(41,2,5,5.0000,1.0000,0.1000),(42,2,6,4.0000,0.5000,0.0750),(43,3,1,3.0000,0.3333,0.0667),(44,3,2,4.0000,0.0000,0.0000),(45,3,3,5.0000,0.0000,0.0000),(46,3,4,4.0000,0.5000,0.0750),(47,3,5,3.0000,0.0000,0.0000),(48,3,6,4.0000,0.5000,0.0750),(49,4,1,5.0000,1.0000,0.2000),(50,4,2,5.0000,1.0000,0.2500),(51,4,3,1.0000,1.0000,0.1500),(52,4,4,5.0000,1.0000,0.1500),(53,4,5,5.0000,1.0000,0.1000),(54,4,6,5.0000,1.0000,0.1500),(55,5,1,2.0000,0.0000,0.0000),(56,5,2,4.0000,0.0000,0.0000),(57,5,3,4.0000,0.2500,0.0375),(58,5,4,3.0000,0.0000,0.0000),(59,5,5,3.0000,0.0000,0.0000),(60,5,6,3.0000,0.0000,0.0000);
INSERT INTO `user` VALUES (1,'Administrator','admin@gmail.com','admin','$2a$10$EVQXZ5ByT2lxh65PVJa9jOIqrNQS2Oi71h2HmEYBtT90pZfkdgW6C','ADMIN');