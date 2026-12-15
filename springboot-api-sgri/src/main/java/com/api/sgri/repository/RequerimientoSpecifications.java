package com.api.sgri.repository;

import org.springframework.data.jpa.domain.Specification;

import com.api.sgri.model.Requerimiento;

public final class RequerimientoSpecifications {

    private RequerimientoSpecifications() {
    }

    public static Specification<Requerimiento> conEstado(String estado) {
        return estado == null ? null : (root, query, cb) -> cb.equal(root.get("estado"), estado);
    }

    public static Specification<Requerimiento> conPrioridad(String prioridad) {
        return prioridad == null ? null : (root, query, cb) -> cb.equal(root.get("prioridad"), prioridad);
    }

    public static Specification<Requerimiento> conTipo(Long tipoId) {
        return tipoId == null ? null : (root, query, cb) -> cb.equal(root.get("tipoRequerimiento").get("id"), tipoId);
    }

    public static Specification<Requerimiento> conCategoria(String categoria) {
        return categoria == null ? null : (root, query, cb) -> cb.equal(root.get("categoria"), categoria);
    }

    public static Specification<Requerimiento> conEmisor(Long usuarioId) {
        return usuarioId == null ? null : (root, query, cb) -> cb.equal(root.get("usuarioEmisor").get("id"), usuarioId);
    }

    public static Specification<Requerimiento> conDestinatario(Long usuarioId) {
        return usuarioId == null ? null : (root, query, cb) -> cb.equal(root.get("usuarioDestinatario").get("id"), usuarioId);
    }

    public static Specification<Requerimiento> desde(String fechaHora) {
        return fechaHora == null ? null
                : (root, query, cb) -> cb.greaterThanOrEqualTo(root.<String>get("fechaHora"), fechaHora);
    }

    public static Specification<Requerimiento> antesDe(String fechaHora) {
        return fechaHora == null ? null
                : (root, query, cb) -> cb.lessThan(root.<String>get("fechaHora"), fechaHora);
    }
}
