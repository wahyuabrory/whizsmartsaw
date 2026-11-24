-- 1. Buat Database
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

-- 3. Pembuatan Tabel (Struktur)

CREATE TABLE `user` (
  `id_user` INT NOT NULL AUTO_INCREMENT,
  `nama` VARCHAR(100) NOT NULL,
  `email` VARCHAR(100) NOT NULL,
  `username` VARCHAR(50) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `role` VARCHAR(30) NOT NULL,
  PRIMARY KEY (`id_user`)
);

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