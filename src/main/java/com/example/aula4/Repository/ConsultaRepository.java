package com.example.aula4.Repository;

import com.example.aula4.Model.Consulta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class ConsultaRepository {

    @PersistenceContext
    private EntityManager em;

    public List<Consulta> consultaList() {
        Query query = em.createQuery("from Consulta", Consulta.class);
        return query.getResultList();
    }

    public List<Consulta> filtrar(Long medicoId, Long pacienteId, LocalDateTime dataInicio, LocalDateTime dataFim) {
        return em.createQuery(
                        "select c from Consulta c "
                                + "where (:medicoId is null or c.medico.id = :medicoId) "
                                + "and (:pacienteId is null or c.paciente.id = :pacienteId) "
                                + "and (:dataInicio is null or c.date >= :dataInicio) "
                                + "and (:dataFim is null or c.date <= :dataFim) "
                                + "order by c.date desc",
                        Consulta.class)
                .setParameter("medicoId", medicoId)
                .setParameter("pacienteId", pacienteId)
                .setParameter("dataInicio", dataInicio)
                .setParameter("dataFim", dataFim)
                .getResultList();
    }

    public void save(Consulta consulta) {
        em.persist(consulta);
    }

    public Consulta consulta(Long id) {
        return em.find(Consulta.class, id);
    }

    public void remove(Long id) {
        Consulta c = em.find(Consulta.class, id);
        if (c != null) {
            em.remove(c);
        }
    }

    public void update(Consulta consulta) {
        em.merge(consulta);
    }
}
