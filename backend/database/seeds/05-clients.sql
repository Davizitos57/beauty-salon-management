WITH clientes (
    codigo,
    nome,
    telefone,
    email
) AS (
    VALUES
        ('01', 'Ana Paula Ribeiro',    '31000000101', 'ana.ribeiro@example.com'),
        ('02', 'Beatriz Almeida',      '31000000102', 'beatriz.almeida@example.com'),
        ('03', 'Camila Ferreira',      '31000000103', 'camila.ferreira@example.com'),
        ('04', 'Patrícia Oliveira',    '31000000104', 'patricia.oliveira@example.com'),
        ('05', 'Renata Martins',        '31000000105', NULL),
        ('06', 'Fernanda Costa',        '31000000106', 'fernanda.costa@example.com'),
        ('07', 'Larissa Gomes',         '31000000107', 'larissa.gomes@example.com'),
        ('08', 'Isabela Nascimento',   '31000000108', NULL),
        ('09', 'Carolina Souza',        '31000000109', 'carolina.souza@example.com'),
        ('10', 'Márcia Rodrigues',     '31000000110', NULL),
        ('11', 'Daniela Lopes',         '31000000111', 'daniela.lopes@example.com'),
        ('12', 'Vanessa Carvalho',      '31000000112', 'vanessa.carvalho@example.com')
)
INSERT INTO clients (
    id,
    name,
    cellphone_number,
    email
)
SELECT
    md5('elisete:client:' || c.codigo)::uuid,
    c.nome,
    c.telefone,
    c.email
FROM clientes c
ON CONFLICT DO NOTHING;