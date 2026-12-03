package com.yaku.repository;

import com.yaku.db.ConexionDB;
import com.yaku.model.Paquete;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Repositorio del catalogo de paquetes sobre H2 (JDBC). El reemplazo completo
 * se hace en una transaccion: o se guarda el arreglo entero o nada.
 */
public class PaqueteRepositorySQL implements IPaqueteRepository {

    private Connection conexion() throws SQLException {
        return ConexionDB.getInstancia().getConexion();
    }

    @Override
    public List<Paquete> listarTodos() {
        List<Paquete> lista = new ArrayList<>();
        try (Statement st = conexion().createStatement();
             ResultSet rs = st.executeQuery("SELECT nombre, clases, precio FROM paquetes ORDER BY id")) {
            while (rs.next()) {
                lista.add(new Paquete(rs.getString("nombre"), rs.getInt("clases"), rs.getDouble("precio")));
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo leer el catalogo de paquetes", e);
        }
        return lista;
    }

    @Override
    public void reemplazarTodos(Paquete[] paquetes) {
        Connection c = null;
        try {
            c = conexion();
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                st.execute("DELETE FROM paquetes");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO paquetes (nombre, clases, precio) VALUES (?, ?, ?)")) {
                for (Paquete p : paquetes) {
                    ps.setString(1, p.nombre());
                    ps.setInt(2, p.clases());
                    ps.setDouble(3, p.precio());
                    ps.addBatch();
                }
                ps.executeBatch();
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
            throw new RepositorioException("No se pudo guardar el catalogo de paquetes", e);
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
}
