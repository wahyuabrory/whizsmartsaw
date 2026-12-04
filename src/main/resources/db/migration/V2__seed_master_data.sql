-- V2__seed_master_data.sql
-- Data master awal sesuai BAB III & BAB IV:
-- 1) Akun Admin (admin / admin123) & Manajer (manajer / manajer123)
-- 2) 5 Dimensi SERVQUAL baku (C1-C5, BENEFIT terkunci)
-- 3) 6 Unit Pelayanan Utama Hotel Grand Whiz Poins Simatupang (A1-A6)
-- 4) 30 Butir Uraian Aspek Kuesioner (P01-P30) sesuai Lampiran 1
-- 5) 1 Periode Evaluasi DRAFT awal (2026-Q4) beserta bobot prioritas awal manajemen (80, 95, 85, 75, 65)

INSERT INTO users (username, password_hash, full_name, role, is_active) VALUES
    ('admin',   '$2a$10$sjZvqee34aaiQvB7W9iH3OxSVJn1Lm277f1.pzMgqGTwlxB5skVSS', 'Staf QA Hotel', 'ADMIN', 1),
    ('manajer', '$2a$10$5hGdoqa2iVZuAHwrcovkE.PmoI3LTkSKQeoEDsv9OiHS0IDp4qL9O', 'Manajer Operasional Hotel', 'MANAGER', 1);

INSERT INTO servqual_criteria (code, name, attribute_type, description) VALUES
    ('C1', 'Tangibles (Bukti Fisik)', 'BENEFIT',
     'Ketersediaan, kondisi, dan kebersihan fasilitas fisik, perlengkapan, sarana pendukung, serta kerapian penampilan personel penyedia layanan.'),
    ('C2', 'Reliability (Keandalan)', 'BENEFIT',
     'Kemampuan penyedia jasa memberikan pelayanan secara tepat waktu, konsisten, akurat sejak awal, serta sesuai dengan standar.'),
    ('C3', 'Responsiveness (Daya Tanggap)', 'BENEFIT',
     'Kesediaan dan kecepatan personel dalam membantu pelanggan, merespons permintaan, serta menangani keluhan secara sigap.'),
    ('C4', 'Assurance (Jaminan)', 'BENEFIT',
     'Pengetahuan, kompetensi, kesopanan, dan keramahan personel sehingga mampu menumbuhkan rasa aman serta kepercayaan pelanggan.'),
    ('C5', 'Empathy (Empati)', 'BENEFIT',
     'Perhatian tulus secara personal kepada pelanggan, pemahaman terhadap kebutuhan spesifik pelanggan, serta kemudahan akses komunikasi dan pelayanan.');

INSERT INTO service_units (code, name, description, is_active, sort_order) VALUES
    ('A1', 'Pelayanan Front Office', 'Resepsionis, proses reservasi, check-in, check-out, layanan concierge, serta kenyamanan area lobi.', 1, 1),
    ('A2', 'Pelayanan Kamar dan Housekeeping', 'Kenyamanan kamar tidur dan kamar mandi, kebersihan harian, penggantian linen, serta kelengkapan amenities.', 1, 2),
    ('A3', 'Pelayanan Restoran dan Sarapan', 'Kualitas rasa, variasi hidangan sarapan dan restoran, suasana ruang makan, serta kesigapan staf.', 1, 3),
    ('A4', 'Pelayanan Room Service 24 Jam', 'Layanan pesan-antar makanan ke kamar selama 24 jam, ketepatan pesanan, estimasi pengantaran, dan tray clearance.', 1, 4),
    ('A5', 'Pelayanan Fasilitas Rekreasi dan Kebugaran', 'Kebersihan dan kelayakan kolam renang outdoor, pusat kebugaran (fitness center), ruang spa, dan area bilas.', 1, 5),
    ('A6', 'Pelayanan Ruang Pertemuan dan Banquet', 'Kesiapan tata ruang meeting room, perangkat audio-visual, Wi-Fi, jamuan coffee break, dan koordinasi acara MICE.', 1, 6);

INSERT INTO questionnaire_items (service_unit_id, criteria_id, item_code, aspect_statement, is_active) VALUES
    -- A1: Pelayanan Front Office
    ((SELECT id FROM service_units WHERE code='A1'), (SELECT id FROM servqual_criteria WHERE code='C1'), 'P01',
     'Kebersihan, kenyamanan, dan penataan area lobi serta meja resepsionis, termasuk kelengkapan sarana pendukung dan kerapian penampilan staf front office.', 1),
    ((SELECT id FROM service_units WHERE code='A1'), (SELECT id FROM servqual_criteria WHERE code='C2'), 'P02',
     'Ketepatan dan keakuratan proses reservasi, check-in, dan check-out sesuai pesanan kamar serta standar waktu yang dijanjikan.', 1),
    ((SELECT id FROM service_units WHERE code='A1'), (SELECT id FROM servqual_criteria WHERE code='C3'), 'P03',
     'Kecepatan dan kesigapan staf front office serta concierge dalam membantu permintaan tamu, menangani antrean, dan merespons keluhan.', 1),
    ((SELECT id FROM service_units WHERE code='A1'), (SELECT id FROM servqual_criteria WHERE code='C4'), 'P04',
     'Pengetahuan informasi hotel, sikap sopan santun, keramahan staf front office, serta rasa aman atas kerahasiaan data dan barang titipan tamu.', 1),
    ((SELECT id FROM service_units WHERE code='A1'), (SELECT id FROM servqual_criteria WHERE code='C5'), 'P05',
     'Perhatian personal staf front office dalam memahami kebutuhan khusus tamu (seperti permintaan kamar tertentu atau bantuan informasi lokal) serta kemudahan berkomunikasi.', 1),

    -- A2: Pelayanan Kamar dan Housekeeping
    ((SELECT id FROM service_units WHERE code='A2'), (SELECT id FROM servqual_criteria WHERE code='C1'), 'P06',
     'Kebersihan, kerapian, dan kenyamanan kamar tidur beserta kamar mandi, termasuk kondisi tempat tidur, pencahayaan, pendingin ruangan, dan kelengkapan amenities kamar.', 1),
    ((SELECT id FROM service_units WHERE code='A2'), (SELECT id FROM servqual_criteria WHERE code='C2'), 'P07',
     'Konsistensi pelaksanaan pembersihan kamar, penggantian linen atau handuk, serta pengisian ulang perlengkapan kamar secara tepat waktu dan sesuai standar hotel.', 1),
    ((SELECT id FROM service_units WHERE code='A2'), (SELECT id FROM servqual_criteria WHERE code='C3'), 'P08',
     'Kecepatan tanggap petugas housekeeping dalam memenuhi permintaan tambahan (seperti handuk, bantal, atau perlengkapan mandi) serta menangani keluhan teknis di kamar.', 1),
    ((SELECT id FROM service_units WHERE code='A2'), (SELECT id FROM servqual_criteria WHERE code='C4'), 'P09',
     'Kejujuran, kesopanan, dan profesionalisme petugas housekeeping yang menumbuhkan rasa aman dan kepercayaan tamu terhadap keamanan barang pribadi di dalam kamar.', 1),
    ((SELECT id FROM service_units WHERE code='A2'), (SELECT id FROM servqual_criteria WHERE code='C5'), 'P10',
     'Kepedulian petugas housekeeping dalam menyesuaikan jadwal pembersihan dengan privasi tamu serta memperhatikan permintaan khusus selama menginap.', 1),

    -- A3: Pelayanan Restoran dan Sarapan
    ((SELECT id FROM service_units WHERE code='A3'), (SELECT id FROM servqual_criteria WHERE code='C1'), 'P11',
     'Kebersihan, kenyamanan suasana, dan kerapian tata letak area restoran, kualitas peralatan makan, tampilan penyajian hidangan, serta kerapian seragam staf restoran.', 1),
    ((SELECT id FROM service_units WHERE code='A3'), (SELECT id FROM servqual_criteria WHERE code='C2'), 'P12',
     'Kesesuaian rasa, kesegaran, dan variasi menu sarapan maupun restoran dengan standar hotel bintang empat, serta ketersediaan hidangan sepanjang jam operasional.', 1),
    ((SELECT id FROM service_units WHERE code='A3'), (SELECT id FROM servqual_criteria WHERE code='C3'), 'P13',
     'Kecepatan staf restoran dalam menyambut tamu, mengarahkan tempat duduk, menyajikan pesanan atau mengisi ulang hidangan prasmanan, serta membersihkan meja.', 1),
    ((SELECT id FROM service_units WHERE code='A3'), (SELECT id FROM servqual_criteria WHERE code='C4'), 'P14',
     'Penguasaan informasi menu dan bahan makanan (termasuk jaminan kehigienisan dan kesegaran sajian) serta kesopanan dan keramahan staf restoran dalam melayani tamu.', 1),
    ((SELECT id FROM service_units WHERE code='A3'), (SELECT id FROM servqual_criteria WHERE code='C5'), 'P15',
     'Perhatian personal staf restoran terhadap preferensi atau kebutuhan diet khusus tamu (seperti makanan anak, alergi, atau permintaan penyajian khusus) secara ramah dan tulus.', 1),

    -- A4: Pelayanan Room Service 24 Jam
    ((SELECT id FROM service_units WHERE code='A4'), (SELECT id FROM servqual_criteria WHERE code='C1'), 'P16',
     'Kebersihan dan kerapian kemasan atau peralatan penyajian hidangan yang diantar ke kamar, ketersediaan informasi menu di kamar, serta kerapian penampilan petugas pengantar.', 1),
    ((SELECT id FROM service_units WHERE code='A4'), (SELECT id FROM servqual_criteria WHERE code='C2'), 'P17',
     'Kesesuaian jenis, jumlah, suhu, dan kualitas hidangan yang diterima dengan pesanan tamu, serta ketepatan waktu pengantaran sesuai estimasi yang diinformasikan.', 1),
    ((SELECT id FROM service_units WHERE code='A4'), (SELECT id FROM servqual_criteria WHERE code='C3'), 'P18',
     'Kecepatan petugas dalam menerima panggilan pemesanan 24 jam, memproses pesanan, menindaklanjuti kendala pesanan, serta mengambil kembali peralatan makan dari kamar.', 1),
    ((SELECT id FROM service_units WHERE code='A4'), (SELECT id FROM servqual_criteria WHERE code='C4'), 'P19',
     'Kejelasan konfirmasi rincian pesanan dan harga, jaminan kebersihan serta keamanan penyajian makanan, serta sikap sopan dan profesional petugas pengantar di kamar tamu.', 1),
    ((SELECT id FROM service_units WHERE code='A4'), (SELECT id FROM servqual_criteria WHERE code='C5'), 'P20',
     'Kemudahan menghubungi layanan room service kapan pun selama 24 jam serta perhatian petugas dalam mengakomodasi catatan atau penyesuaian menu dari tamu.', 1),

    -- A5: Pelayanan Fasilitas Rekreasi dan Kebugaran
    ((SELECT id FROM service_units WHERE code='A5'), (SELECT id FROM servqual_criteria WHERE code='C1'), 'P21',
     'Kebersihan, kondisi perawatan, dan kelengkapan fasilitas kolam renang, peralatan fitness center, ruang spa, serta ruang bilas dan perlengkapan pendukung (handuk dan loker).', 1),
    ((SELECT id FROM service_units WHERE code='A5'), (SELECT id FROM servqual_criteria WHERE code='C2'), 'P22',
     'Ketersediaan dan kelayakan fungsi peralatan kebugaran, ketepatan jam operasional fasilitas rekreasi, serta konsistensi pelaksanaan jadwal layanan spa sesuai reservasi.', 1),
    ((SELECT id FROM service_units WHERE code='A5'), (SELECT id FROM servqual_criteria WHERE code='C3'), 'P23',
     'Kesigapan petugas area kolam renang, fitness center, dan spa dalam membantu tamu, menyediakan perlengkapan pendukung, serta menangani kendala penggunaan fasilitas.', 1),
    ((SELECT id FROM service_units WHERE code='A5'), (SELECT id FROM servqual_criteria WHERE code='C4'), 'P24',
     'Kompetensi petugas atau terapis, penerapan standar keselamatan dan kebersihan area fasilitas, serta sikap sopan yang memberikan rasa aman dan nyaman selama beraktivitas.', 1),
    ((SELECT id FROM service_units WHERE code='A5'), (SELECT id FROM servqual_criteria WHERE code='C5'), 'P25',
     'Perhatian petugas dalam memahami kebutuhan kenyamanan atau preferensi kebugaran dan relaksasi masing-masing tamu serta kemudahan memperoleh informasi penggunaan fasilitas.', 1),

    -- A6: Pelayanan Ruang Pertemuan dan Banquet
    ((SELECT id FROM service_units WHERE code='A6'), (SELECT id FROM servqual_criteria WHERE code='C1'), 'P26',
     'Kebersihan, kenyamanan tata ruang, pencahayaan, dan penataan meja kursi ruang pertemuan, serta kelengkapan fasilitas pendukung (proyektor, layar, sistem suara, dan Wi-Fi).', 1),
    ((SELECT id FROM service_units WHERE code='A6'), (SELECT id FROM servqual_criteria WHERE code='C2'), 'P27',
     'Kesiapan ruang pertemuan, kelancaran fungsi perangkat audio-visual, serta ketepatan jadwal penyajian coffee break dan hidangan banquet sesuai kesepakatan acara.', 1),
    ((SELECT id FROM service_units WHERE code='A6'), (SELECT id FROM servqual_criteria WHERE code='C3'), 'P28',
     'Kecepatan tanggap staf banquet dan teknisi dalam membantu kebutuhan mendadak penyelenggara atau peserta rapat serta menangani gangguan teknis selama kegiatan berlangsung.', 1),
    ((SELECT id FROM service_units WHERE code='A6'), (SELECT id FROM servqual_criteria WHERE code='C4'), 'P29',
     'Kompetensi dan profesionalisme staf dalam mengoordinasikan teknis acara, menjaga kelancaran serta keamanan ruang pertemuan, dan bersikap sopan kepada seluruh peserta.', 1),
    ((SELECT id FROM service_units WHERE code='A6'), (SELECT id FROM servqual_criteria WHERE code='C5'), 'P30',
     'Fleksibilitas dan perhatian staf dalam memahami kebutuhan khusus tata letak, jadwal, atau permintaan spesifik penyelenggara dan peserta kegiatan pertemuan (MICE).', 1);

INSERT INTO evaluation_periods (period_code, period_name, start_date, end_date, status) VALUES
    ('2026-Q4', 'Evaluasi Layanan Triwulan IV 2026', '2026-10-01', '2026-12-31', 'DRAFT');

INSERT INTO period_weights (period_id, criteria_id, raw_weight, normalized_weight) VALUES
    ((SELECT id FROM evaluation_periods WHERE period_code='2026-Q4'), (SELECT id FROM servqual_criteria WHERE code='C1'), 80, 0.200000),
    ((SELECT id FROM evaluation_periods WHERE period_code='2026-Q4'), (SELECT id FROM servqual_criteria WHERE code='C2'), 95, 0.237500),
    ((SELECT id FROM evaluation_periods WHERE period_code='2026-Q4'), (SELECT id FROM servqual_criteria WHERE code='C3'), 85, 0.212500),
    ((SELECT id FROM evaluation_periods WHERE period_code='2026-Q4'), (SELECT id FROM servqual_criteria WHERE code='C4'), 75, 0.187500),
    ((SELECT id FROM evaluation_periods WHERE period_code='2026-Q4'), (SELECT id FROM servqual_criteria WHERE code='C5'), 65, 0.162500);
