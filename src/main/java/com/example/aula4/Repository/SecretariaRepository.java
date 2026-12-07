package com.example.aula4.Repository;

import com.example.aula4.Model.Secretaria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SecretariaRepository extends JpaRepository<Secretaria, Long> {

    @Query("""
            select s from Secretaria s
            left join s.usuario u
            where :busca is null or trim(:busca) = ''
               or lower(s.nome) like lower(concat('%', trim(:busca), '%'))
               or lower(s.cpf) like lower(concat('%', trim(:busca), '%'))
               or lower(s.email) like lower(concat('%', trim(:busca), '%'))
               or lower(coalesce(u.login, '')) like lower(concat('%', trim(:busca), '%'))
            order by s.nome asc
            """)
    List<Secretaria> buscar(@Param("busca") String busca);
}
