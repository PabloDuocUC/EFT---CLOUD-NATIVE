-- Eventos iniciales (no se duplican si el script se ejecuta de nuevo)
WHENEVER SQLERROR EXIT SQL.SQLCODE

MERGE INTO eventos e
USING (
  SELECT 'Concierto Rock Calama' nombre, DATE '2027-01-16' fecha, 25000 precio FROM dual UNION ALL
  SELECT 'Festival de Jazz del Desierto', DATE '2027-02-06', 18000 FROM dual UNION ALL
  SELECT 'Obra de Teatro Antofagasta', DATE '2027-03-12', 15000 FROM dual
) d
ON (e.nombre = d.nombre)
WHEN NOT MATCHED THEN
  INSERT (nombre, fecha, precio) VALUES (d.nombre, d.fecha, d.precio);

COMMIT;
EXIT
