package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Alternatif;
import com.spk.model.Kriteria;
import com.spk.model.Nilai;
import com.spk.model.SubKriteria;
import com.spk.service.NilaiService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class NilaiDAO implements NilaiService{

    private final Connection conn;

    public NilaiDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public boolean isNilaiExist(int idAlternatif) {
        PreparedStatement st = null;
        ResultSet rs = null;
        
        try {
            String sql = "SELECT COUNT(*) FROM nilai WHERE id_alternatif = ?";
            st = conn.prepareStatement(sql);
            st.setInt(1, idAlternatif);
            rs = st.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public void insertBatch(List<Nilai> nilaiList) {
        PreparedStatement st = null;

        try {
            String sql = "INSERT INTO nilai (id_alternatif, id_kriteria, id_sub_kriteria) "
                       + "VALUES (?, ?, ?) "
                       + "ON DUPLICATE KEY UPDATE id_sub_kriteria = VALUES(id_sub_kriteria)";

            st = conn.prepareStatement(sql);

            for (Nilai n : nilaiList) {

                st.setInt(1, n.getAlternatif().getIdAlternatif());
                st.setInt(2, n.getKriteria().getIdKriteria());
                st.setInt(3, n.getSubKriteria().getIdSubKriteria());

                st.addBatch();
            }

            st.executeBatch();
            st.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void updateBatch(List<Nilai> nilaiList) {

        PreparedStatement st = null;

        try {

            String sql = "UPDATE nilai "
                       + "SET id_sub_kriteria=? "
                       + "WHERE id_alternatif=? "
                       + "AND id_kriteria=?";

            st = conn.prepareStatement(sql);

            for (Nilai n : nilaiList) {

                st.setInt(1, n.getSubKriteria().getIdSubKriteria());
                st.setInt(2, n.getAlternatif().getIdAlternatif());
                st.setInt(3, n.getKriteria().getIdKriteria());

                st.addBatch();
            }

            st.executeBatch();
            st.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }

    }

    @Override
    public void deleteByAlternatif(int idAlternatif) {
        PreparedStatement st = null;
        String sql = "DELETE FROM nilai WHERE id_alternatif = ?";
        
        try {
            st = conn.prepareStatement(sql);
            st.setInt(1, idAlternatif);
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public List<Nilai> getNilaiByAlternatif(int idAlternatif) {

        List<Nilai> nilaiList = new ArrayList<>();

        PreparedStatement st = null;
        ResultSet rs = null;

        try {

            String sql =
                    "SELECT "
                    + "n.id_nilai, "
                    + "a.id_alternatif, "
                    + "a.kode_alternatif, "
                    + "a.nama, "
                    + "a.alamat, "
                    + "k.id_kriteria, "
                    + "k.nama_kriteria, "
                    + "k.bobot, "
                    + "k.sifat, "
                    + "sk.id_sub_kriteria, "
                    + "sk.nama_sub_kriteria, "
                    + "sk.nilai "
                    + "FROM nilai n "
                    + "JOIN alternatif a ON a.id_alternatif=n.id_alternatif "
                    + "JOIN kriteria k ON k.id_kriteria=n.id_kriteria "
                    + "JOIN sub_kriteria sk ON sk.id_sub_kriteria=n.id_sub_kriteria "
                    + "WHERE n.id_alternatif=? "
                    + "ORDER BY k.kode_kriteria";

            st = conn.prepareStatement(sql);

            st.setInt(1, idAlternatif);

            rs = st.executeQuery();

            while (rs.next()) {

                Nilai nilai = new Nilai();

                nilai.setIdNilai(rs.getInt("id_nilai"));

                Alternatif alternatif = new Alternatif();

                alternatif.setIdAlternatif(rs.getInt("id_alternatif"));
                alternatif.setKodeAlternatif(rs.getString("kode_alternatif"));
                alternatif.setNamaPelanggan(rs.getString("nama"));
                alternatif.setAlamat(rs.getString("alamat"));

                nilai.setAlternatif(alternatif);

                Kriteria kriteria = new Kriteria();

                kriteria.setIdKriteria(rs.getInt("id_kriteria"));
                kriteria.setNamaKriteria(rs.getString("nama_kriteria"));
                kriteria.setBobot(rs.getDouble("bobot"));
                kriteria.setSifat(rs.getString("sifat"));

                nilai.setKriteria(kriteria);

                SubKriteria sub = new SubKriteria();

                sub.setIdSubKriteria(rs.getInt("id_sub_kriteria"));
                sub.setNamaSubKriteria(rs.getString("nama_sub_kriteria"));
                sub.setNilai(rs.getDouble("nilai"));

                nilai.setSubKriteria(sub);

                nilaiList.add(nilai);

            }

            rs.close();
            st.close();

        } catch (SQLException e) {

            e.printStackTrace();

        }

        return nilaiList;

    }

    @Override
    public List<Integer> getAlternatifWithNilai() {
        List<Integer> ids = new ArrayList<>();
        PreparedStatement st = null;
        ResultSet rs = null;
        try {
            String sql = "SELECT DISTINCT id_alternatif FROM nilai";
            st = conn.prepareStatement(sql);
            rs = st.executeQuery();
            while (rs.next()) {
                ids.add(rs.getInt("id_alternatif"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ids;
    }
}
