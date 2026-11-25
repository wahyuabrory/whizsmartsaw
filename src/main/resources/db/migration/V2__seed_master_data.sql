-- Seed 5 dimensi baku SERVQUAL (bobot awal setara)
INSERT INTO criteria (code, name, description, type, raw_weight, normalized_weight, is_active) VALUES
    ('C1', 'Tangibles (Bukti Fisik)', 'Penampilan fisik fasilitas hotel, perlengkapan kamar, kebersihan, dan kerapian staf.', 'BENEFIT', 20.0, 0.2000, 1),
    ('C2', 'Reliability (Keandalan)', 'Kemampuan memberikan layanan yang dijanjikan secara akurat, tepat waktu, dan konsisten.', 'BENEFIT', 20.0, 0.2000, 1),
    ('C3', 'Responsiveness (Daya Tanggap)', 'Kesigapan staf dalam membantu tamu dan memberikan pelayanan yang cepat.', 'BENEFIT', 20.0, 0.2000, 1),
    ('C4', 'Assurance (Jaminan)', 'Pengetahuan, kesopanan, kompetensi staf, serta rasa aman dan nyaman bagi tamu.', 'BENEFIT', 20.0, 0.2000, 1),
    ('C5', 'Empathy (Empati)', 'Perhatian tulus dan kepedulian personal terhadap kebutuhan masing-masing tamu.', 'BENEFIT', 20.0, 0.2000, 1);

-- Seed 6 unit layanan utama Hotel Grand Whiz Poins Simatupang
INSERT INTO service_alternatives (code, name, description, is_active) VALUES
    ('A1', 'Pelayanan Front Office', 'Resepsionis, proses check-in dan check-out, serta layanan concierge.', 1),
    ('A2', 'Pelayanan Kamar dan Housekeeping', 'Kebersihan kamar, kenyamanan tempat tidur, dan kelengkapan fasilitas kamar.', 1),
    ('A3', 'Pelayanan Restoran dan Sarapan', 'Kualitas hidangan, variasi menu, dan pelayanan food & beverage dining.', 1),
    ('A4', 'Pelayanan Room Service 24 Jam', 'Kecepatan pengantaran, ketepatan pesanan, dan kualitas sajian ke kamar.', 1),
    ('A5', 'Pelayanan Fasilitas Rekreasi dan Kebugaran', 'Kolam renang, fitness center, dan fasilitas relaksasi atau spa.', 1),
    ('A6', 'Pelayanan Ruang Pertemuan dan Banquet', 'Kesiapan meeting room, perlengkapan audio-visual, dan jamuan acara.', 1);

-- Seed 2 akun awal (password default: admin123 dan manajer123)
INSERT INTO users (username, full_name, password_hash, role, is_active) VALUES
    ('admin', 'Staf QA Hotel (Admin)', '$2a$10$sjZvqee34aaiQvB7W9iH3OxSVJn1Lm277f1.pzMgqGTwlxB5skVSS', 'ADMIN', 1),
    ('manajer', 'Manajemen Hotel', '$2a$10$5hGdoqa2iVZuAHwrcovkE.PmoI3LTkSKQeoEDsv9OiHS0IDp4qL9O', 'MANAJER', 1);
