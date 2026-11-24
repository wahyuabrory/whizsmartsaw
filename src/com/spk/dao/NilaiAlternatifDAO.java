package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Report;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import com.spk.service.NilaiAlternatifService;

public class NilaiAlternatifDAO implements NilaiAlternatifService{

    private final Connection conn;

    public NilaiAlternatifDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public List<Report> getData(int itemsPerPage, int currentPage) {

        PreparedStatement st = null;
        ResultSet rs = null;

        List<Report> list = new ArrayList<>();

        try {

            String sql = BASE_SQL +
                    "GROUP BY a.id_alternatif, a.nama " +
                    "ORDER BY a.nama " +
                    "LIMIT ? OFFSET ?";

            st = conn.prepareStatement(sql);

            st.setInt(1, itemsPerPage);
            st.setInt(2, (currentPage - 1) * itemsPerPage);

            rs = st.executeQuery();

            while (rs.next()) {
                list.add(map(rs));
            }

            rs.close();
            st.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    @Override
    public List<Report> searchData(String keyword, int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<Report> list = new ArrayList<>();

        try {
            String sql = BASE_SQL +
                    "WHERE a.nama LIKE ? " +
                    "GROUP BY a.id_alternatif, a.nama " +
                    "ORDER BY a.nama " +
                    "LIMIT ? OFFSET ?";

            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setInt(2, itemsPerPage);
            st.setInt(3, (currentPage - 1) * itemsPerPage);

            rs = st.executeQuery();

            while (rs.next()) {
                list.add(map(rs));
            }

            rs.close();
            st.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    @Override
    public int getTotalItems(String keyword) {
        PreparedStatement st = null;
        ResultSet rs = null;

        String sql =
                "SELECT COUNT(*) total " +
                "FROM alternatif " +
                "WHERE nama LIKE ?";

        try {
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");

            rs = st.executeQuery();

            if (rs.next()) {
                return rs.getInt("total");
            } else {
                return 0;
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            return 0;
        }
    }

    private static final String BASE_SQL =
        "SELECT " +
        "a.nama, " +

        "MAX(CASE WHEN k.kode_kriteria='C1' THEN sk.nama_sub_kriteria END) AS Lokasi, " +
        "MAX(CASE WHEN k.kode_kriteria='C2' THEN sk.nama_sub_kriteria END) AS Pelayanan, " +
        "MAX(CASE WHEN k.kode_kriteria='C3' THEN sk.nama_sub_kriteria END) AS Harga, " +
        "MAX(CASE WHEN k.kode_kriteria='C4' THEN sk.nama_sub_kriteria END) AS Kebersihan, " +
        "MAX(CASE WHEN k.kode_kriteria='C5' THEN sk.nama_sub_kriteria END) AS Fasilitas, " +
        "MAX(CASE WHEN k.kode_kriteria='C6' THEN sk.nama_sub_kriteria END) AS Kenyamanan " +

        "FROM nilai n " +
        "JOIN alternatif a ON n.id_alternatif = a.id_alternatif " +
        "JOIN kriteria k ON n.id_kriteria = k.id_kriteria " +
        "JOIN sub_kriteria sk ON n.id_sub_kriteria = sk.id_sub_kriteria ";
    
    private Report map(ResultSet rs) throws SQLException {

        Report model = new Report();

        model.setNamaPelanggan(rs.getString("nama"));

        model.setLokasi(rs.getString("Lokasi"));
        model.setPelayanan(rs.getString("Pelayanan"));
        model.setHarga(rs.getString("Harga"));
        model.setKebersihan(rs.getString("Kebersihan"));
        model.setFasilitas(rs.getString("Fasilitas"));
        model.setKenyamanan(rs.getString("Kenyamanan"));

        return model;
    }
    
}
