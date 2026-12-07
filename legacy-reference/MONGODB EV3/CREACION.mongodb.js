
use("krisis_db");

// 1. Crear colección
db.createCollection("albumes");

// 2. Insertar un álbum
db.albumes.insertOne({
    codigo_album: 1,
    titulo: "Corazones",
    fecha_lanzamiento: new Date("1990-05-20"),
    discografica: {
        codigo: 2,
        nombre: "Universal Music",
        pais: "Chile"
    },
    artistas: [
        {
            codigo: 1,
            nombre_artistico: "Los Prisioneros"
        }
    ],
    canciones: [
        {
            codigo: 10,
            titulo: "Tren al Sur",
            duracion_segundos: 336,
            artistas: [
                {
                    codigo: 1,
                    nombre_artistico: "Los Prisioneros"
                }
            ],
            generos: ["Synthpop"],
            idiomas_letra: ["es"],
            estado: "publicado"
        }
    ],
    estado: "publicado"
});

// 3. Insertar varios álbumes
db.albumes.insertMany([
    {
        codigo_album: 2,
        titulo: "Canción Animal",
        fecha_lanzamiento: new Date("1990-08-07"),
        discografica: {
            codigo: 1,
            nombre: "Sony Music"
        },
        artistas: [
            {
                codigo: 2,
                nombre_artistico: "Soda Stereo"
            }
        ],
        canciones: [
            {
                codigo: 20,
                titulo: "De Música Ligera",
                duracion_segundos: 212,
                artistas: [
                    {
                        codigo: 2,
                        nombre_artistico: "Soda Stereo"
                    }
                ],
                generos: ["Rock en Español"],
                idiomas_letra: ["es"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    },
    {
        codigo_album: 3,
        titulo: "El Mal Querer",
        fecha_lanzamiento: new Date("2018-11-02"),
        discografica: {
            codigo: 1,
            nombre: "Sony Music"
        },
        artistas: [
            {
                codigo: 3,
                nombre_artistico: "Rosalía"
            }
        ],
        canciones: [
            {
                codigo: 30,
                titulo: "Malamente",
                fecha_lanzamiento: new Date("2018-05-30"),
                duracion_segundos: 150,
                artistas: [
                    {
                        codigo: 3,
                        nombre_artistico: "Rosalía"
                    }
                ],
                generos: ["Nuevo Flamenco"],
                idiomas_letra: ["es"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    },
    {
        codigo_album: 4,
        titulo: "Clics Modernos",
        fecha_lanzamiento: new Date("1983-11-05"),
        discografica: {
            codigo: 4,
            nombre: "EMI Records"
        },
        artistas: [
            {
                codigo: 4,
                nombre_artistico: "Charly García"
            }
        ],
        canciones: [
            {
                codigo: 40,
                titulo: "Nos Siguen Pegando Abajo",
                duracion_segundos: 208,
                artistas: [
                    {
                        codigo: 4,
                        nombre_artistico: "Charly García"
                    }
                ],
                generos: ["New Wave"],
                idiomas_letra: ["es"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    }
]);


//. 4 documentos más 
use("krisis_db");
db.albumes.insertMany([
    {
        codigo_album: 5,
        titulo: "Bocanada",
        fecha_lanzamiento: new Date("1999-06-28"),
        discografica: {
            codigo: 3,
            nombre: "BMG",
            pais: "Argentina"
        },
        artistas: [
            {
                codigo: 5,
                nombre_artistico: "Gustavo Cerati"
            }
        ],
        canciones: [
            {
                codigo: 50,
                titulo: "Puente",
                duracion_segundos: 273,
                artistas: [
                    {
                        codigo: 5,
                        nombre_artistico: "Gustavo Cerati"
                    }
                ],
                generos: ["Rock Alternativo", "Electrónica"],
                idiomas_letra: ["es"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    },
    {
        codigo_album: 6,
        titulo: "Un Verano Sin Ti",
        fecha_lanzamiento: new Date("2022-05-06"),
        discografica: {
            codigo: 7,
            nombre: "Rimas Entertainment",
            pais: "Puerto Rico"
        },
        artistas: [
            {
                codigo: 6,
                nombre_artistico: "Bad Bunny"
            }
        ],
        canciones: [
            {
                codigo: 60,
                titulo: "Tití Me Preguntó",
                duracion_segundos: 243,
                artistas: [
                    {
                        codigo: 6,
                        nombre_artistico: "Bad Bunny"
                    }
                ],
                generos: ["Reggaeton", "Trap"],
                idiomas_letra: ["es"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    },
    {
        codigo_album: 7,
        titulo: "Future Nostalgia",
        fecha_lanzamiento: new Date("2020-03-27"),
        discografica: {
            codigo: 8,
            nombre: "Warner Records",
            pais: "Reino Unido"
        },
        artistas: [
            {
                codigo: 7,
                nombre_artistico: "Dua Lipa"
            }
        ],
        canciones: [
            {
                codigo: 70,
                titulo: "Levitating",
                duracion_segundos: 203,
                artistas: [
                    {
                        codigo: 7,
                        nombre_artistico: "Dua Lipa"
                    }
                ],
                generos: ["Pop", "Synthpop"],
                idiomas_letra: ["en"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    },
    {
        codigo_album: 8,
        titulo: "Pateando Piedras",
        fecha_lanzamiento: new Date("1986-09-15"),
        discografica: {
            codigo: 4,
            nombre: "EMI Records",
            pais: "Chile"
        },
        artistas: [
            {
                codigo: 1,
                nombre_artistico: "Los Prisioneros"
            }
        ],
        canciones: [
            {
                codigo: 80,
                titulo: "El Baile de los que Sobran",
                duracion_segundos: 322,
                artistas: [
                    {
                        codigo: 1,
                        nombre_artistico: "Los Prisioneros"
                    }
                ],
                generos: ["New Wave", "Rock en Español"],
                idiomas_letra: ["es"],
                estado: "publicado"
            }
        ],
        estado: "publicado"
    }
]);

// 4. Verificar documentos
use("krisis_db");
db.albumes.countDocuments({});

use("krisis_db");
db.albumes.find({});
