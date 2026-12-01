package com.example.aula4.Repository;

import com.example.aula4.Model.Paciente;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PacienteRepository {

    @PersistenceContext
    private EntityManager em;

    public List<Paciente> pacienteList() {
        Query query = em.createQuery("from Paciente", Paciente.class);
        return query.getResultList();
    }

    public List<Paciente> buscar(String termo) {
        if (termo == null || termo.isBlank()) {
            return pacienteList();
        }
        String filtro = "%" + termo.trim().toLowerCase() + "%";
        return em.createQuery(
                        "select p from Paciente p where lower(p.nome) like :filtro "
                                + "or lower(p.cpf) like :filtro "
                                + "or lower(coalesce(p.convenio, '')) like :filtro "
                                + "order by p.nome asc",
                        Paciente.class)
                .setParameter("filtro", filtro)
                .getResultList();
    }

    public void save(Paciente paciente) {
        em.persist(paciente);
    }

    public Paciente paciente(Long id) {
        return em.find(Paciente.class, id);
    }

    public void remove(Long id) {
        Paciente p = em.find(Paciente.class, id);
        if (p != null) {
            em.remove(p);
        }
    }

    public void update(Paciente paciente) {
        em.merge(paciente);
    }
}
