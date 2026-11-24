package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.HasilSMART;
import com.spk.model.RankingSMART;
import com.spk.model.Report;
import com.spk.service.HasilSMARTService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HasilSMARTDAO implements HasilSMARTService {

    private final Connection conn;

    public HasilSMARTDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public void deleteHasil() {
        PreparedStatement st = null;
        try {
            String sql = "DELETE FROM detail_smart";
            st = conn.prepareStatement(sql);
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (st != null) {
                    st.close();
                }
            } catch (SQLException e) {
            }
        }
    }

    @Override
    public void insertHasil(List<HasilSMART> list) {
        PreparedStatement st = null;
        try {
            String sql = "INSERT INTO detail_smart "
                       + "(id_alternatif, id_kriteria, nilai_awal, nilai_utility, nilai_preferensi) "
                       + "VALUES (?,?,?,?,?)";

            st = conn.prepareStatement(sql);

            for (HasilSMART hasil : list) {
                st.setInt(1, hasil.getAlternatif().getIdAlternatif());
                st.setInt(2, hasil.getKriteria().getIdKriteria());
                st.setDouble(3, hasil.getNilaiAwal());
                st.setDouble(4, hasil.getNilaiUtility());
                st.setDouble(5, hasil.getNilaiPreferensi());
                st.addBatch();
            }
            st.executeBatch();

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (st != null) {
                    st.close();
                }
            } catch (SQLException e) {
            }
        }
    }

    @Override
    public void deleteRanking() {
        PreparedStatement st = null;
        try {
            String sql = "DELETE FROM hasil_smart";
            st = conn.prepareStatement(sql);
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (st != null) {
                    st.close();
                }
            } catch (SQLException e) {
            }
        }
    }

    @Override
    public void insertRanking(List<RankingSMART> list) {
        PreparedStatement st = null;
        try {
            String sql = "INSERT INTO hasil_smart "
                       + "(id_alternatif, nilai_preferensi, ranking, tingkat_kepuasan) "
                       + "VALUES (?, ?, ?, ?)";

            st = conn.prepareStatement(sql);

            for (RankingSMART ranking : list) {
                st.setInt(1, ranking.getAlternatif().getIdAlternatif());
                st.setDouble(2, ranking.getNilaiPreferensi());
                st.setInt(3, ranking.getRanking());
                st.setString(4, ranking.getTingkatKepuasan());
                
                st.addBatch();
            }
            st.executeBatch();

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (st != null) {
                    st.close();
                }
            } catch (SQLException e) {
            }
        }
    }

    @Override
    public List<Report> getDataHasilSMART(int itemsPerPage, int currentPage) {
        List<Report> list = new ArrayList<>();
        String sql = BASE_SQL +
                     "GROUP BY a.id_alternatif, a.nama " +
                     "ORDER BY a.nama " +
                     "LIMIT ? OFFSET ?";

        try (PreparedStatement st = conn.prepareStatement(sql)) {
            st.setInt(1, itemsPerPage);
            st.setInt(2, (currentPage - 1) * itemsPerPage);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Report> searchDataHasilSMART(String keyword, int itemsPerPage, int currentPage) {
        List<Report> list = new ArrayList<>();
        String sql = BASE_SQL +
                     "WHERE a.nama LIKE ? " +
                     "GROUP BY a.id_alternatif, a.nama " +
                     "ORDER BY a.nama " +
                     "LIMIT ? OFFSET ?";

        try (PreparedStatement st = conn.prepareStatement(sql)) {
            st.setString(1, "%" + keyword + "%");
            st.setInt(2, itemsPerPage);
            st.setInt(3, (currentPage - 1) * itemsPerPage);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public int getTotalItemsHasilSMART(String keyword) {
        String sql = "SELECT COUNT(*) FROM (SELECT a.id_alternatif FROM detail_smart ds " +
                     "JOIN alternatif a ON ds.id_alternatif = a.id_alternatif " +
                     "WHERE a.nama LIKE ? " +
                     "GROUP BY a.id_alternatif) AS total_rows";

        try (PreparedStatement st = conn.prepareStatement(sql)) {
            st.setString(1, "%" + keyword + "%");
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
    
    private static final String BASE_SQL =
        "SELECT \n" +
        "    a.nama,\n" +
        "    MAX(CASE WHEN k.kode_kriteria = 'C1' THEN ds.nilai_preferensi END) AS Lokasi,\n" +
        "    MAX(CASE WHEN k.kode_kriteria = 'C2' THEN ds.nilai_preferensi END) AS Pelayanan,\n" +
        "    MAX(CASE WHEN k.kode_kriteria = 'C3' THEN ds.nilai_preferensi END) AS Harga,\n" +
        "    MAX(CASE WHEN k.kode_kriteria = 'C4' THEN ds.nilai_preferensi END) AS Kebersihan,\n" +
        "    MAX(CASE WHEN k.kode_kriteria = 'C5' THEN ds.nilai_preferensi END) AS Fasilitas,\n" +
        "    MAX(CASE WHEN k.kode_kriteria = 'C6' THEN ds.nilai_preferensi END) AS Kenyamanan\n" +
        "FROM detail_smart ds\n" +
        "JOIN alternatif a ON ds.id_alternatif = a.id_alternatif\n" +
        "JOIN kriteria k ON ds.id_kriteria = k.id_kriteria ";

    private Report map(ResultSet rs) throws SQLException {
        Report model = new Report();
        model.setNamaPelanggan(rs.getString("nama"));

        model.setLokasi(String.format("%.4f", rs.getDouble("Lokasi")));
        model.setPelayanan(String.format("%.4f", rs.getDouble("Pelayanan")));
        model.setHarga(String.format("%.4f", rs.getDouble("Harga")));
        model.setKebersihan(String.format("%.4f", rs.getDouble("Kebersihan")));
        model.setFasilitas(String.format("%.4f", rs.getDouble("Fasilitas")));
        model.setKenyamanan(String.format("%.4f", rs.getDouble("Kenyamanan")));

        return model;
    }
}