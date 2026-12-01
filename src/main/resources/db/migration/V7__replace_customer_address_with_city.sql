-- Sellers now show only their city (see City.java), not an address. Addresses that name a city are kept
-- as that city (for example "Skopje", "Скопје" or "Bitola"); the rest are dropped.
ALTER TABLE customer ADD COLUMN city varchar(30);

UPDATE customer
SET city = 'SKOPJE'
WHERE lower(trim(address)) IN ('skopje', 'скопје');

UPDATE customer
SET city = upper(trim(address))
WHERE city IS NULL
  AND upper(trim(address)) IN ('ARACINOVO', 'BEROVO', 'BITOLA', 'BOGDANCI', 'BOGOVINJE', 'BOSILOVO', 'BRVENICA', 'CASKA', 'CENTAR_ZUPA', 'CESINOVO_OBLESEVO', 'CUCER_SANDEVO', 'DEBAR', 'DEBARCA', 'DELCEVO', 'DEMIR_HISAR', 'DEMIR_KAPIJA', 'DOJRAN', 'DOLNENI', 'GEVGELIJA', 'GOSTIVAR', 'GRADSKO', 'ILINDEN', 'JEGUNOVCE', 'KARBINCI', 'KAVADARCI', 'KICEVO', 'KOCANI', 'KONCE', 'KRATOVO', 'KRIVA_PALANKA', 'KRIVOGASTANI', 'KRUSEVO', 'KUMANOVO', 'LIPKOVO', 'LOZOVO', 'MAKEDONSKA_KAMENICA', 'MAKEDONSKI_BROD', 'MAVROVO_I_ROSTUSA', 'MOGILA', 'NEGOTINO', 'NOVACI', 'NOVO_SELO', 'OHRID', 'PEHCEVO', 'PETROVEC', 'PLASNICA', 'PRILEP', 'PROBISTIP', 'RADOVIS', 'RANKOVCE', 'RESEN', 'ROSOMAN', 'SOPISTE', 'STARO_NAGORICANE', 'STIP', 'STRUGA', 'STRUMICA', 'STUDENICANI', 'SVETI_NIKOLE', 'TEARCE', 'TETOVO', 'VALANDOVO', 'VASILEVO', 'VELES', 'VEVCANI', 'VINICA', 'VRAPCISTE', 'ZELENIKOVO', 'ZELINO', 'ZRNOVCI');

ALTER TABLE customer DROP COLUMN address;
