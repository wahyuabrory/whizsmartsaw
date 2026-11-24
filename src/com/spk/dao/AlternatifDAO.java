package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Alternatif;
import com.spk.service.AlternatifService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AlternatifDAO implements AlternatifService{

    private final Connection conn;

    public AlternatifDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public void insertData(Alternatif model) {
        PreparedStatement st = null;
        
        try {
            String sql = "INSERT INTO alternatif(kode_alternatif, nama, kontak, alamat) VALUES (?,?,?,?)";
            st = conn.prepareStatement(sql);
            
            st.setString(1, model.getKodeAlternatif());
            st.setString(2, model.getNamaPelanggan());
            st.setString(3, model.getKontak());
            st.setString(4, model.getAlamat());
            
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void updateData(Alternatif model) {
        PreparedStatement st = null;
        
        try {
            String sql = "UPDATE alternatif SET nama=?, kontak=?, alamat=? WHERE id_alternatif=?";
            st = conn.prepareStatement(sql);
            
            st.setString(1, model.getNamaPelanggan());
            st.setString(2, model.getKontak());
            st.setString(3, model.getAlamat());
            st.setInt(4, model.getIdAlternatif());
            
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void deleteData(int idAlternatif) {
        PreparedStatement st = null;
        
        try {
            String sql = "DELETE FROM alternatif WHERE id_alternatif=?";
            st = conn.prepareStatement(sql);
            
            st.setInt(1, idAlternatif);
            
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void resetAutoIncrement() {
        PreparedStatement st = null;
        
        try {
            String sql = "ALTER TABLE alternatif AUTO_INCREMENT = 1;";
            st = conn.prepareStatement(sql);
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public List<Alternatif> getData(int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<Alternatif> list = new ArrayList<>();
        
        try {
            String sql = "SELECT id_alternatif, kode_alternatif, nama, kontak, alamat " +
                    "FROM alternatif " +
                    "LIMIT ? OFFSET ?";
            st = conn.prepareStatement(sql);
            st.setInt(1, itemsPerPage);
            st.setInt(2, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            
            while (rs.next()) {
                Alternatif modelAlternatif = new Alternatif();
                modelAlternatif.setIdAlternatif(rs.getInt("id_alternatif"));
                modelAlternatif.setKodeAlternatif(rs.getString("kode_alternatif"));
                modelAlternatif.setNamaPelanggan(rs.getString("nama"));
                modelAlternatif.setKontak(rs.getString("kontak"));
                modelAlternatif.setAlamat(rs.getString("alamat"));
                
                list.add(modelAlternatif);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return list;
    }

    @Override
    public List<Alternatif> searchData(String keyword, int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<Alternatif> list = new ArrayList<>();
        
        try {
            String sql = "SELECT id_alternatif, kode_alternatif, nama, kontak, alamat " +
                    "FROM alternatif "
                    + "WHERE kode_alternatif LIKE ? OR nama LIKE ? OR kontak LIKE ? OR alamat LIKE ? " +
                    "LIMIT ? OFFSET ?";
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
            st.setString(4, "%" + keyword + "%");
            st.setInt(5, itemsPerPage);
            st.setInt(6, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            
            while (rs.next()) {
                Alternatif modelAlternatif = new Alternatif();
                modelAlternatif.setIdAlternatif(rs.getInt("id_alternatif"));
                modelAlternatif.setKodeAlternatif(rs.getString("kode_alternatif"));
                modelAlternatif.setNamaPelanggan(rs.getString("nama"));
                modelAlternatif.setKontak(rs.getString("kontak"));
                modelAlternatif.setAlamat(rs.getString("alamat"));
                
                list.add(modelAlternatif);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return list;
    }

    @Override
    public String generateKodeAlternatif() {
        PreparedStatement st = null;
        ResultSet rs = null;
        String urutan = null;

        try {
            String sql = "SELECT kode_alternatif FROM alternatif "
                       + "ORDER BY CAST(SUBSTRING(kode_alternatif,2) AS UNSIGNED) DESC LIMIT 1";

            st = conn.prepareStatement(sql);
            rs = st.executeQuery();

            int nomor;
            if (rs.next()) {
                String lastKode = rs.getString("kode_alternatif");
                nomor = Integer.parseInt(lastKode.substring(1)) + 1;
            } else {
                nomor = 1;
            }

            urutan = "A" + nomor;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return urutan;
    }

    @Override
    public int getTotalItems(String keyword) {
        PreparedStatement st = null;
        ResultSet rs = null;
        String sql = "SELECT COUNT(*) AS total "
                + "FROM alternatif "
                + "WHERE kode_alternatif LIKE ? OR nama LIKE ? OR kontak LIKE ? OR alamat LIKE ? ";

        try {
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
            st.setString(4, "%" + keyword + "%");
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
    
}
