# Historias de usuario implementadas

Cada fila dice qué pantalla y qué clases implementan la historia y qué tests la prueban.
Las consultas SQL de referencia de cada historia están en [DATABASE.md](DATABASE.md#8-consultas-de-referencia-por-historia-de-usuario).

## Sprint 1

| HU | Rol | Historia | Responsable | Controlador → modelo | Tests |
|---|---|---|---|---|---|
| 35220 | Administrador | Consultar una vista general de los grados, cursos y matriculaciones de la universidad. | Alejandro Rivada Rodríguez | `AdminOfertaController` → `GradoRepository`, `CursoRepository`, `MatriculacionModel` | Parcial: solo las consultas (`GradoModelGestionTest` TF-06, `CursoModelGestionTest` TF-01 y TF-02) |
| 35223 | Administrador | Gestionar el ciclo de vida de los grados y los cursos. | Alejandro Rivada Rodríguez | `AdminOfertaController` → `GradoModel`, `CursoModel`, `AnoAcademicoModel` | `GradoModelGestionTest`, `GradoModelModificacionTest`, `CursoModelGestionTest`, `CursoModelModificacionTest`, `AnoAcademicoModelTest`, `AnoAcademicoModelNuevoAnoTest` |
| 35226 | Secretario | Consultar las matriculaciones de los cursos, grados y grupos. | Alejandro El Harchi Argüelles | `SecretarioController` → `GestionMatriculaModel` | `GestionMatriculaModelTest` |
| 35229 | Secretario | Gestionar el ciclo de vida de las matrículas y grupos. | Alejandro El Harchi Argüelles | `SecretarioController`, `MainController` (al arrancar) → `GestionMatriculaModel` | `GestionMatriculaModelTest` |
| 35232 | Estudiante | Consultar mis matriculaciones. | Andrea Ivanov García | `MisMatriculasController` → `MatriculacionModel` | `MatriculacionConsultaModelTest`, `ReglasDTOTest` (y `EstudianteNavegacionTest`, que no se ejecuta en `mvn test`) |
| 35235 | Estudiante | Solicitar mi matriculación en los grados y cursos ofertados por la universidad. | Andrea Ivanov García | `SolicitudMatriculaController` → `MatriculacionModel` | `MatriculacionSolicitudModelTest` (y `SolicitudMatriculaViewTest`, que no se ejecuta en `mvn test`) |
| 35239 | Profesor | Gestionar los cursos y grupos en los que imparto docencia. | Nicolás Pérez Fernández | `ProfesorController`, `MainController` (cierre automático al arrancar), `SecretarioController` (avisos) → `ActaModel` | `ActaModelTest` |
| 35243 | Profesor | Proponer nuevas asignaturas para los grados en los que imparto docencia. | Nicolás Pérez Fernández | `ProfesorController` → `PropuestaModel` | `PropuestaModelTest` |

## Sprint 2

| HU | Rol | Historia | Responsable | Controlador → modelo | Tests |
|---|---|---|---|---|---|
| 35987 | Estudiante | Matricularme a las microcredenciales para completar mi curriculum de estudiante. | Andrea Ivanov García | `SolicitudMicrocredencialController` → `InscripcionMicrocredencialModel`, `MatriculacionModel` | `InscripcionMicrocredencialModelTest` (y `SolicitudMicrocredencialViewTest`, que no se ejecuta en `mvn test`) |
| 36410 | Sistema | Cancelar de manera automática las microcredenciales que no alcancen el porcentaje mínimo de plazas cubiertas al concluir su periodo de matriculación para optimizar recursos académicos. | Andrea Ivanov García | `MainController` (al arrancar), `ProfesorController`, `MisMatriculasController` → `MicrocredencialModel`, `InscripcionMicrocredencialModel` | `MicrocredencialBajaDemandaTest` |
| 36459 | Profesor | Calificar a los alumnos inscritos en la microcredencial que imparto y cerrar el acta para registrar formalmente sus calificaciones. | Nicolás Pérez Fernández | `ProfesorController` (pestaña "Microcredenciales"), `MainController` (cierre automático al arrancar) → `ActaMicrocredencialModel` → `ActaMicrocredencialRepository` | `ActaMicrocredencialModelTest` (y `ProfesorActaMicrocredencialViewTest`, que no se ejecuta en `mvn test`) |
| 35994 | Secretario | Revisar las propuestas de microcredenciales para aprobarlas o rechazarlas. | Alejandro El Harchi Argüelles | `RevisionMicrocredencialController` (pestaña de `SecretarioController`) → `RevisionMicrocredencialModel` → `RevisionMicrocredencialRepository` | `RevisionMicrocredencialModelTest` (y `RevisionMicrocredencialViewTest`, que no se ejecuta en `mvn test`) |

## Sprint 3

| HU | Rol | Historia | Responsable | Controlador → modelo | Tests |
|---|---|---|---|---|---|
| 37150 | Profesor | Como profesor responsable de una FIP (interno o externo) quiero calificar a los asistentes como 'APTO' o 'NO APTO' para registrar si han superado la formación. | Nicolás Pérez Fernández | `ProfesorController` (pestaña "FIP") → `ActaFipModel` → `ActaFipRepository`, `InscripcionFipRepository` | `ActaFipModelTest`, `ActaFipRepositoryTest`, `ProfesorCalificacionFipViewTest` |
| 37151 | Profesor | Como profesor inscrito como asistente en una FIP quiero consultar mis FIP para hacer seguimiento de mi formación. | Nicolás Pérez Fernández | `ProfesorController` (pestaña "Mis formaciones") → `InscripcionFIPModel` → `InscripcionFipRepository` | `FipsProfesorAsistenteTest`, `InscripcionFipRepositoryTest`, `ProfesorMisFormacionesViewTest` |

## Notas

- **35243:** el profesor rellena un formulario con los datos de la propuesta (curso) para los grados en los que imparte docencia. Las propuestas podrán incluirse en cursos posteriores del grado o grados a los que se adscriben; su revisión queda para un sprint futuro.
- **35987:**
  - **Asistente por pasos y arquitectura desacoplada:** la matriculación en microcredenciales cuenta con su propia vista y controlador (`SolicitudMicrocredencialView` y `SolicitudMicrocredencialController`) respaldados por `InscripcionMicrocredencialModel` y `MatriculaMicrocredencialRepository`, siguiendo un flujo guiado de selección, resumen consolidado, pasarela de pago telemático y diálogo de confirmación con botones localizados en castellano («Sí» / «No»).
  - **Acceso por rama de conocimiento:** se valida que el estudiante solo acceda a microcredenciales de la misma rama en la que tiene una matrícula de grado no cancelada en el año académico actual (`getRamasHabilitadas`).
  - **Exclusión de permanencia y sin tope de créditos:** los créditos de las microcredenciales no computan para los hitos de permanencia anuales ($\ge 12$ ECTS) ni acumulados ($\ge 90$ ECTS), y no existe límite máximo de créditos ECTS totales que el alumno pueda cursar mediante microcredenciales.
  - **Precios y pasarela de pago:** se calcula a razón de 20,00 € / crédito ECTS (`creditos × PRECIO_CREDITO`). El pago con tarjeta valida la plaza inmediatamente (`INSCRITA`, `pagoValidado = 1`); la transferencia o carta de pago queda en estado `SOLICITADA` (`pagoValidado = 0`) para su posterior cotejo por secretaría.
  - **Persistencia en base de datos:** inserción transaccional atómica en `MatriculaMicrocredencial` ligada a la matrícula anual del alumno, validando cupo de plazas disponibles (`pagoValidado = 1 < plazas`) y bloqueando solicitudes duplicadas en la misma microcredencial.
- **36410:**
  - **Proceso por lotes en arranque:** `MainController.actualizarEstadosPorFecha()` invoca `MicrocredencialModel.cancelarPorBajaDemanda(fechaHoy)` al iniciar la aplicación y al recargar la base de datos.
  - **Criterio del 10% el día previo al cierre de matriculación:** conforme a la aclaración docente, para toda microcredencial `ACEPTADA` con `date(finMatriculacion, '-1 day') <= fechaHoy`, primero se cancelan por `IMPAGO` las inscripciones en estado `SOLICITADA` (`pagoValidado = 0`) y a continuación se evalúa si las inscripciones con `pagoValidado = 1` alcanzan al menos el 10% de `plazas`. Si no alcanzan el 10%, la microcredencial pasa a `CANCELADA_BAJA_DEMANDA` (registrando `fechaCancelacion`) y sus inscripciones pasan a `CANCELADA` con `motivoCancelacion = 'BAJA_DEMANDA'` y `fechaBaja`.
  - **Notificación en vistas de Profesor y Estudiante:** el profesor visualiza la microcredencial como «Cancelada por baja demanda» junto a su fecha de cancelación en la pestaña «Microcredenciales» de `ProfesorView`, y el estudiante visualiza sus microcredenciales y el estado «Cancelada por baja demanda» en la pestaña «Microcredenciales» de `MisMatriculasView`.
- **35994:** pestaña "Propuestas de Microcredenciales" de Secretaría. Lista las microcredenciales PROPUESTAS (curso, profesor, créditos, periodo de impartición, rama y plazas). Al aceptarla pasa a ACEPTADA y queda en la oferta; al rechazarla se exige el motivo (máximo 500 caracteres), pasa a RECHAZADA con ese motivo y queda invalidada: el profesor tendría que crear otra propuesta. En los dos casos se guarda la fecha de resolución, pero no qué secretario la resolvió. El profesor no ve todavía el motivo del rechazo en su pantalla.
- **36459:** en la pestaña "Microcredenciales" del profesor, al seleccionar una microcredencial sale su acta debajo, solo con los alumnos que tienen la inscripción pagada (INSCRITA o FINALIZADA). Solo la ve y la califica el profesor que la imparte.
  - **Notas:** de 0 a 10 (coma o punto), vacía o `NP` = no presentado. Se ponen y cambian desde el inicio de la impartición hasta cerrar el acta, y se guardan todas o ninguna.
  - **Cierre manual:** desde el fin de la microcredencial (nunca antes, confirmado por el PO) y hasta 15 días después, con confirmación. Las inscripciones INSCRITAS y la microcredencial pasan a FINALIZADA y se guarda la fecha (`cierreAutomatico = 0`).
  - **Cierre automático:** al arrancar y al recargar la BD, `MainController` llama a `ActaMicrocredencialModel.cerrarActasVencidas` después del lote de baja demanda. Cierra las actas que llevan más de 15 días (plazo aprobado por el cliente) desde el fin, con fecha fin + 15 días (`cierreAutomatico = 1`).
  - **La BD lo garantiza:** `ck_microcredencial_cierreActa` (cierre entre el fin y el fin + 15 días) y `ck_microcredencial_cierreAutomatico` (el del sistema, en fin + 15 días).
  - **Alumno:** solo ve la nota en "Mis matriculaciones" con el acta cerrada (`NP` si no tiene).
- **Tests de vista:** los de `src/test/java/view` abren ventanas, así que `pom.xml` no los incluye en `mvn test` ni en el CI. Se ejecutan a mano con `mvn test -Dtest=EstudianteNavegacionTest,SolicitudMatriculaViewTest,SolicitudMicrocredencialViewTest,RevisionMicrocredencialViewTest,ProfesorActaMicrocredencialViewTest,ProfesorCalificacionFipViewTest,ProfesorMisFormacionesViewTest`.
- **37150:** el formador externo entra por el login de profesor y solo ve la pestaña "FIP". Se califica desde el fin de la FIP hasta 15 días después con el acta abierta (supuesto, igual que el acta de microcredenciales); el cierre del acta de la FIP queda para otra historia.
- **37151:** respuestas del PO: el asistente ve su resultado solo cuando se cierra el acta (antes, `PENDIENTE` aunque ya esté calificado), se listan todas sus FIP (pasadas, en curso y futuras) y no se muestran más datos que código, nombre, fechas y resultado. La regla de ocultar el resultado está en `InscripcionFIPModel.getFipsProfesorAsistente`, no en el SQL. El formador externo no tiene la pestaña porque no puede ser asistente.
