package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Ranking;
import com.spk.service.RankingService;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RankingDAO implements RankingService {

    private final Connection conn;

    public RankingDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public List<Ranking> getDataRanking(int itemsPerPage, int currentPage) {
        List<Ranking> list = new ArrayList<>();
        String sql = BASE_SQL + "ORDER BY saw.ranking ASC LIMIT ? OFFSET ?";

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
    public List<Ranking> searchDataRanking(String keyword, int itemsPerPage, int currentPage) {
        List<Ranking> list = new ArrayList<>();
        String sql = BASE_SQL + "WHERE a.nama LIKE ? ORDER BY saw.ranking ASC LIMIT ? OFFSET ?";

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
    public int getTotalItemsRanking(String keyword) {
        String sql = "SELECT COUNT(*) total FROM alternatif a " +
                     "JOIN hasil_saw saw ON a.id_alternatif = saw.id_alternatif " +
                     "JOIN hasil_smart smart ON a.id_alternatif = smart.id_alternatif " +
                     "WHERE a.nama LIKE ?";

        try (PreparedStatement st = conn.prepareStatement(sql)) {
            st.setString(1, "%" + keyword + "%");
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return rs.getInt("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private static final String BASE_SQL =
        "SELECT a.nama, " +
        "saw.nilai_preferensi AS nilai_saw, saw.tingkat_kepuasan AS kepuasan_saw, saw.ranking AS ranking_saw, " +
        "smart.nilai_preferensi AS nilai_smart, smart.tingkat_kepuasan AS kepuasan_smart, smart.ranking AS ranking_smart, " +
        "(saw.ranking - smart.ranking) AS selisih " +
        "FROM alternatif a " +
        "JOIN hasil_saw saw ON a.id_alternatif = saw.id_alternatif " +
        "JOIN hasil_smart smart ON a.id_alternatif = smart.id_alternatif ";

    private Ranking map(ResultSet rs) throws SQLException {
        Ranking model = new Ranking();
        model.setNamaPelanggan(rs.getString("nama"));

        // Data SAW
        model.setNilaiSAW(rs.getDouble("nilai_saw"));
        model.setKepuasanSAW(rs.getString("kepuasan_saw"));
        model.setRankingSAW(rs.getInt("ranking_saw"));

        // Data SMART
        model.setNilaiSMART(rs.getDouble("nilai_smart"));
        model.setKepuasanSMART(rs.getString("kepuasan_smart"));
        model.setRankingSMART(rs.getInt("ranking_smart"));

        model.setSelisih(rs.getInt("selisih"));
        return model;
    }
}