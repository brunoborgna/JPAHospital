package org.example;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.NoResultException;
import jakarta.persistence.Persistence;
import jakarta.persistence.TypedQuery;
import org.example.entidades.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        // inicializa la fabrica de entidades
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("hospital-persistence-unit");
        EntityManager em = emf.createEntityManager();

        System.out.println("--- SISTEMA DE GESTION HOSPITALARIA INICIADO ---");

        // Declaraciones iniciales (para mantener alcance y referencias estables)
        Hospital hospital = null;
        Departamento pediatria = null;
        Medico drSanchez = null;
        Medico draDiaz = null;
        Medico drLedesma = null;
        Paciente p1 = null;
        Paciente p2 = null;
        Sala salaTrauma = null;
        Sala salaNeuro = null;
        Sala salaPedia = null;
        Cita cita1 = null;

        try {
            // =================================================================
            // CREACION DE DATOS E INICIALIZACION
            // =================================================================
            System.out.println("\n--- 🏥 CREACION DE DATOS BASE ---");
            em.getTransaction().begin();

            // creacion del hospital
            hospital = Hospital.builder()
                    .nombre("hospital general de cordoba")
                    .direccion("av colon 5000 cordoba")
                    .telefono("351-111-2222")
                    .build();

            // creacion de departamentos y su asociacion al hospital
            Departamento traumatologia = Departamento.builder().nombre("traumatologia").especialidadMedica(EspecialidadMedica.TRAUMATOLOGIA).build();
            pediatria = Departamento.builder().nombre("pediatria").especialidadMedica(EspecialidadMedica.PEDIATRIA).build();
            Departamento neurologia = Departamento.builder().nombre("neurologia").especialidadMedica(EspecialidadMedica.NEUROLOGIA).build();

            hospital.agregarDepartamento(traumatologia);
            hospital.agregarDepartamento(pediatria);
            hospital.agregarDepartamento(neurologia);

            // creacion de salas por departamento
            salaTrauma = traumatologia.crearSala("T-301", "quirofano");
            salaPedia = pediatria.crearSala("P-105", "internacion infantil");
            salaNeuro = neurologia.crearSala("N-402", "diagnostico");

            // creacion y asociacion de medicos
            drSanchez = Medico.builder()
                    .nombre("ricardo").apellido("sanchez").dni("22333444")
                    .fechaNacimiento(LocalDate.of(1975, 3, 20))
                    .tipoSangre(TipoSangre.O_NEGATIVO)
                    .matricula(new Matricula("MP-12345")) // VALOR VALIDO
                    .especialidadMedica(EspecialidadMedica.TRAUMATOLOGIA)
                    .build();
            traumatologia.agregarMedico(drSanchez);

            draDiaz = Medico.builder()
                    .nombre("ana").apellido("diaz").dni("33444555")
                    .fechaNacimiento(LocalDate.of(1988, 7, 12))
                    .tipoSangre(TipoSangre.A_POSITIVO)
                    .matricula(new Matricula("MP-54321")) // VALOR VALIDO
                    .especialidadMedica(EspecialidadMedica.PEDIATRIA)
                    .build();
            pediatria.agregarMedico(draDiaz);

            drLedesma = Medico.builder()
                    .nombre("marcos").apellido("ledesma").dni("40101202")
                    .fechaNacimiento(LocalDate.of(1992, 10, 5))
                    .tipoSangre(TipoSangre.AB_NEGATIVO)
                    .matricula(new Matricula("MP-98765")) // VALOR VALIDO
                    .especialidadMedica(EspecialidadMedica.NEUROLOGIA)
                    .build();
            neurologia.agregarMedico(drLedesma);

            // creacion de pacientes
            p1 = Paciente.builder()
                    .nombre("juana").apellido("gimenez").dni("35123456")
                    .fechaNacimiento(LocalDate.of(1995, 1, 15))
                    .tipoSangre(TipoSangre.A_NEGATIVO)
                    .telefono("351-400-0000").direccion("calle central 10")
                    .build();
            p1.getHistoriaClinica().agregarDiagnostico("fractura de perone");

            p2 = Paciente.builder()
                    .nombre("luis").apellido("rojas").dni("28999888")
                    .fechaNacimiento(LocalDate.of(1978, 3, 20))
                    .tipoSangre(TipoSangre.B_POSITIVO)
                    .telefono("351-500-0000").direccion("bv san juan 50")
                    .build();

            hospital.agregarPaciente(p2);
            hospital.agregarPaciente(p1);

            // persistir solo el hospital; el resto se guarda por cascadeType.all
            em.persist(hospital);
            em.getTransaction().commit();
            System.out.println("✅ DATOS INICIALES (HOSPITAL DEPTOS MEDICOS PACIENTES) GUARDADOS");

            // =================================================================
            // PROGRAMACION Y PERSISTENCIA DE CITAS
            // =================================================================
            em.getTransaction().begin();
            System.out.println("\n--- 🗓️ PROGRAMANDO CITAS FUTURAS ---");

            // Obtenemos entidades MANEJADAS para la nueva transaccion
            Medico medicoTraumaM = em.find(Medico.class, drSanchez.getIdM());
            Medico draDiazM = em.find(Medico.class, draDiaz.getIdM());
            Medico medicoNeuroM = em.find(Medico.class, drLedesma.getIdM());

            Paciente paciente1M = em.find(Paciente.class, p1.getIdP());
            Paciente paciente2M = em.find(Paciente.class, p2.getIdP());

            Sala salaTraumaM = em.find(Sala.class, salaTrauma.getIdS());
            Sala salaPediaM = em.find(Sala.class, salaPedia.getIdS());
            Sala salaNeuroM = em.find(Sala.class, salaNeuro.getIdS());


            // cita 1: juana con dr sanchez (programada)
            cita1 = Cita.builder()
                    .paciente(paciente1M).medico(medicoTraumaM).sala(salaTraumaM)
                    .fechaHora(LocalDateTime.now().plusDays(10).withHour(9).withMinute(0))
                    .costo(new BigDecimal("7500.00"))
                    .estado(EstadoCita.PROGRAMADA)
                    .observaciones("revision de yeso")
                    .build();

            // cita 2: luis con dra diaz (pediatria) - cita pasada para estadisticas
            Cita cita2 = Cita.builder()
                    .paciente(paciente2M).medico(draDiazM).sala(salaPediaM)
                    .fechaHora(LocalDateTime.now().minusDays(5).withHour(11).withMinute(0))
                    .costo(new BigDecimal("5500.00"))
                    .estado(EstadoCita.COMPLETADA)
                    .observaciones("control de rutina pediatrico")
                    .build();

            // cita 3: juana con dr ledesma (neurologia)
            Cita cita3 = Cita.builder()
                    .paciente(paciente1M).medico(medicoNeuroM).sala(salaNeuroM)
                    .fechaHora(LocalDateTime.now().plusDays(20).withHour(14).withMinute(0))
                    .costo(new BigDecimal("9000.00"))
                    .estado(EstadoCita.PROGRAMADA)
                    .observaciones("consulta por migranas")
                    .build();

            em.persist(cita1);
            em.persist(cita2);
            em.persist(cita3);

            // sincronizacion bidireccional
            paciente1M.addCita(cita1); medicoTraumaM.addCita(cita1); salaTraumaM.addCita(cita1);
            paciente2M.addCita(cita2); draDiazM.addCita(cita2); salaPediaM.addCita(cita2);
            paciente1M.addCita(cita3); medicoNeuroM.addCita(cita3); salaNeuroM.addCita(cita3);

            em.getTransaction().commit();
            System.out.println("✅ 3 CITAS PROGRAMADAS Y SINCRONIZADAS");

            // =================================================================
            // CONSULTAS JPQL
            // =================================================================

            System.out.println("\n--- 🔍 CONSULTAS JPQL ---");

            // consulta con where y parametros (typedquery para medicos de traumatologia)
            TypedQuery<Medico> qMedicos = em.createQuery(
                    "SELECT m FROM Medico m WHERE m.especialidadMedica = :esp ORDER BY m.apellido", Medico.class);
            qMedicos.setParameter("esp", EspecialidadMedica.TRAUMATOLOGIA);
            System.out.println("\n>>> MEDICOS EN TRAUMATOLOGIA:");
            qMedicos.getResultList().forEach(m -> System.out.println("  - DR " + m.getApellido() + " (MATRICULA " + m.getMatricula().getNumero() + ")"));

            // consulta con order by (proximas citas)
            TypedQuery<Cita> qCitasFuturas = em.createQuery("SELECT c FROM Cita c WHERE c.fechaHora > :now ORDER BY c.fechaHora", Cita.class)
                    .setParameter("now", LocalDateTime.now());
            System.out.println("\n>>> PROXIMAS CITAS PROGRAMADAS:");
            qCitasFuturas.getResultList().forEach(c -> System.out.println("  - " + c.getFechaHora().toLocalDate() + " | PACIENTE " + c.getPaciente().getApellido()));

            // =================================================================
            // ACTUALIZACION DE DATOS
            // =================================================================
            em.getTransaction().begin();

            // buscar la cita para cancelar (cita1)
            Cita citaParaCompletar = em.find(Cita.class, cita1.getId());

            if (citaParaCompletar != null && citaParaCompletar.getEstado() == EstadoCita.PROGRAMADA) {
                System.out.println("  - ESTADO ANTERIOR CITA #" + citaParaCompletar.getId() + " " + citaParaCompletar.getEstado());
                citaParaCompletar.setEstado(EstadoCita.CANCELADA); // cambiamos el estado
                citaParaCompletar.setObservaciones("cita cancelada por emergencia del paciente");
                em.merge(citaParaCompletar); // guardamos los cambios
                System.out.println("  - NUEVO ESTADO " + citaParaCompletar.getEstado());
            }
            em.getTransaction().commit();
            System.out.println("✅ ACTUALIZACION DE ESTADO DE CITA COMPLETADA");

            // =================================================================
            // ESTADISTICAS (consultas de agregacion count)
            // =================================================================
            System.out.println("\n--- 📊 ESTADISTICAS DEL SISTEMA ---");

            // total de pacientes
            Long totalPacientes = em.createQuery("SELECT COUNT(p) FROM Paciente p", Long.class).getSingleResult();
            System.out.println("  - TOTAL DE PACIENTES REGISTRADOS " + totalPacientes);

            // citas por estado
            Long totalCitasCanceladas = em.createQuery(
                            "SELECT COUNT(c) FROM Cita c WHERE c.estado = :estado", Long.class)
                    .setParameter("estado", EstadoCita.CANCELADA)
                    .getSingleResult();
            System.out.println("  - TOTAL DE CITAS CANCELADAS " + totalCitasCanceladas);

            // total de salas
            Long totalSalas = em.createQuery("SELECT COUNT(s) FROM Sala s", Long.class).getSingleResult();
            System.out.println("  - TOTAL DE SALAS REGISTRADAS " + totalSalas);

        } catch (Exception e) {
            System.err.println("!!! ERROR CRITICO EN LA EJECUCION !!!");
            e.printStackTrace();
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                System.err.println(">>> ROLLBACK DE LA TRANSACCION EJECUTADO");
            }
        } finally {
            // cierre de recursos obligatorios
            if (em != null) {
                em.close();
            }
            if (emf != null) {
                emf.close();
            }
        }

        // mensaje de exito
        System.out.println("\nSISTEMA EJECUTADO EXITOSAMENTE");
    }
}