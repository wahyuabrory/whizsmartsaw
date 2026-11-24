package com.spk.tablemodel;

import com.spk.model.Ranking;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

public class TabModRanking extends AbstractTableModel {

    private final List<Ranking> list = new ArrayList<>();

    public Ranking getData(int index){
        return list.get(index);
    }

    public void clear(){
        list.clear();
        fireTableDataChanged();
    }

    public void setData(List<Ranking> list){
        clear();
        this.list.addAll(list);
        fireTableDataChanged();
    }

    private final String[] columnNames = {
        "No",
        "Nama Pelanggan",
        "Nilai SAW",
        "Kepuasan SAW",
        "Ranking SAW",
        "Nilai SMART",
        "Kepuasan SMART",
        "Ranking SMART",
        "Selisih"
    };

    @Override
    public int getRowCount() {
        return list.size();
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    private int rowOffset = 0;

    public void setRowOffset(int offset) {
        this.rowOffset = offset;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {

        Ranking model = list.get(rowIndex);

        switch (columnIndex) {
            case 0: return rowOffset + rowIndex + 1;
            case 1: return model.getNamaPelanggan();
            case 2: return String.format("%.4f", model.getNilaiSAW());
            case 3: return model.getKepuasanSAW();
            case 4: return model.getRankingSAW();
            case 5: return String.format("%.4f", model.getNilaiSMART());
            case 6: return model.getKepuasanSMART();
            case 7: return model.getRankingSMART();
            case 8: return model.getSelisih();
            default: return null;
        }
    }

    @Override
    public String getColumnName(int column) {
        return columnNames[column];
    }
}