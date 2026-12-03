package com.yaku.repository;

import com.yaku.db.ConexionDB;
import com.yaku.model.Horario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Repositorio de horarios sobre H2 (JDBC). Solo persistencia. */
public class HorarioRepositorySQL implements IHorarioRepository {

    private Connection conexion() throws SQLException {
        return ConexionDB.getInstancia().getConexion();
    }

    @Override
    public List<Horario> listarTodos() {
        return consultar("SELECT * FROM horarios ORDER BY dia, turno, estudiante_id", null);
    }

    @Override
    public List<Horario> listarPorEstudiante(String estudianteId) {
        return consultar("SELECT * FROM horarios WHERE estudiante_id = ? ORDER BY dia, turno", estudianteId);
    }

    private List<Horario> consultar(String sql, String parametro) {
        List<Horario> lista = new ArrayList<>();
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            if (parametro != null) {
                ps.setString(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Horario(rs.getString("estudiante_id"), rs.getInt("dia"), rs.getInt("turno")));
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo consultar los horarios", e);
        }
        return lista;
    }

    @Override
    public void reemplazarDe(String estudianteId, Horario[] turnos) {
        Connection c = null;
        try {
            c = conexion();
            c.setAutoCommit(false);
            try (PreparedStatement del = c.prepareStatement("DELETE FROM horarios WHERE estudiante_id = ?")) {
                del.setString(1, estudianteId);
                del.executeUpdate();
            }
            try (PreparedStatement ins = c.prepareStatement(
                    "INSERT INTO horarios (estudiante_id, dia, turno) VALUES (?, ?, ?)")) {
                for (Horario h : turnos) {
                    ins.setString(1, estudianteId);
                    ins.setInt(2, h.dia());
                    ins.setInt(3, h.turno());
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            c.commit();
        } catch (SQLException e) {
            try {
                if (c != null) {
                    c.rollback();
                }
            } catch (SQLException ignorada) {
                // Se informa el error original.
            }
            throw new RepositorioException("No se pudo guardar el horario", e);
        } finally {
            try {
                if (c != null) {
                    c.setAutoCommit(true);
                }
            } catch (SQLException ignorada) {
                // La conexion se reabre en la siguiente operacion si quedo inutilizable.
            }
        }
    }

    @Override
    public int contarPorEstudiante(String estudianteId) {
        try (PreparedStatement ps = conexion().prepareStatement(
                "SELECT COUNT(*) FROM horarios WHERE estudiante_id = ?")) {
            ps.setString(1, estudianteId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo contar los horarios", e);
        }
    }
}
