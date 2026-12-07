// ==========================================
// CREATE
// ==========================================

use("krisis_db");
db.albumes.insertOne({
    codigo_album: 11,
    titulo: "Álbum de Prueba",
    fecha_lanzamiento: new Date("2025-01-01"),
    discografica: {
        codigo: 2,
        nombre: "Universal Music",
        pais: "Chile"
    },
    artistas: [
        {
            codigo: 11,
            nombre_artistico: "Artista de Prueba"
        }
    ],
    canciones: [
        {
            codigo: 110,
            titulo: "Canción de Prueba",
            duracion_segundos: 200,
            artistas: [
                {
                    codigo: 11,
                    nombre_artistico: "Artista de Prueba"
                }
            ],
            generos: ["Pop"],
            idiomas_letra: ["es"],
            reproducciones: 0,
            estado: "borrador"
        }
    ],
    estado: "borrador"
});

use("krisis_db");
db.albumes.insertMany([
    {
        codigo_album: 12,
        titulo: "Horizonte Digital",
        fecha_lanzamiento: new Date("2024-01-15"),
        discografica: {
            codigo: 5,
            nombre: "Nova Records",
            pais: "Chile"
        },
        artistas: [
            {
                codigo: 12,
                nombre_artistico: "Luna Vega"
            }
        ],
        canciones: [
            {
                codigo: 120,
                titulo: "Luces de Ciudad",
                duracion_segundos: 215,
                artistas: [
                    {
                        codigo: 12,
                        nombre_artistico: "Luna Vega"
                    }
                ],
                generos: ["Pop", "Synthpop"],
                idiomas_letra: ["es"],
                reproducciones: 0,
                estado: "borrador"
            },
            {
                codigo: 121,
                titulo: "Otro Lugar",
                duracion_segundos: 198,
                artistas: [
                    {
                        codigo: 12,
                        nombre_artistico: "Luna Vega"
                    }
                ],
                generos: ["Pop"],
                idiomas_letra: ["es"],
                reproducciones: 0,
                estado: "borrador"
            }
        ],
        estado: "borrador"
    },
    {
        codigo_album: 13,
        titulo: "Ecos del Tiempo",
        fecha_lanzamiento: new Date("2024-06-01"),
        discografica: {
            codigo: 6,
            nombre: "Aurora Music",
            pais: "Argentina"
        },
        artistas: [
            {
                codigo: 13,
                nombre_artistico: "Mateo Cruz"
            }
        ],
        canciones: [
            {
                codigo: 130,
                titulo: "Viento del Sur",
                duracion_segundos: 240,
                artistas: [
                    {
                        codigo: 13,
                        nombre_artistico: "Mateo Cruz"
                    }
                ],
                generos: ["Rock", "Indie"],
                idiomas_letra: ["es"],
                reproducciones: 0,
                estado: "borrador"
            },
            {
                codigo: 131,
                titulo: "Sin Fronteras",
                duracion_segundos: 225,
                artistas: [
                    {
                        codigo: 13,
                        nombre_artistico: "Mateo Cruz"
                    }
                ],
                generos: ["Rock"],
                idiomas_letra: ["es"],
                reproducciones: 0,
                estado: "borrador"
            }
        ],
        estado: "borrador"
    }
]);

// ==========================================
// READ
// ==========================================

use("krisis_db");
db.albumes.find({});

use("krisis_db");
db.albumes.find({
    fecha_lanzamiento: {
        $gte: new Date("1990-01-01"),
        $lte: new Date("2000-12-31")
    }
});

use("krisis_db");
db.albumes.find({
    "canciones.generos": {
        $in: ["Synthpop", "New Wave"]
    }
});

use("krisis_db");
db.albumes.find({
    "canciones.generos": {
        $all: ["Pop", "Synthpop"]
    }
});

use("krisis_db");
db.albumes.find({
    "canciones.generos": {
        $nin: ["Reggaeton", "Trap"]
    }
});

use("krisis_db");
db.albumes.find({
    "discografica.nombre": "Sony Music"
});

use("krisis_db");
db.albumes.find({
    $or: [
        { estado: "publicado" },
        { estado: "acceso_anticipado" }
    ]
});

use("krisis_db");
db.albumes.find(
    {},
    {
        _id: 0,
        codigo_album: 1,
        titulo: 1,
        artistas: 1
    }
);

use("krisis_db");
db.albumes.find({})
    .sort({ fecha_lanzamiento: -1 });

use("krisis_db");
db.albumes.find({})
    .limit(5);

use("krisis_db");
db.albumes.distinct("canciones.generos");

// ==========================================
// UPDATE
// ==========================================

use("krisis_db");
db.albumes.updateOne(
    { codigo_album: 1 },
    {
        $set: {
            estado: "acceso_anticipado"
        }
    }
);

use("krisis_db");
db.albumes.updateMany(
    { estado: "acceso_anticipado" },
    {
        $set: {
            estado: "publicado"
        }
    }
);

use("krisis_db");
db.albumes.updateOne(
    { codigo_album: 1 },
    {
        $inc: {
            "canciones.$[cancion].reproducciones": 1
        }
    },
    {
        arrayFilters: [
            { "cancion.codigo": 10 }
        ]
    }
);

use("krisis_db");
db.albumes.updateOne(
    { codigo_album: 1 },
    {
        $unset: {
            "canciones.$[cancion].idiomas_letra": ""
        }
    },
    {
        arrayFilters: [
            { "cancion.codigo": 10 }
        ]
    }
);

// ==========================================
// DELETE
// ==========================================

use("krisis_db");
db.albumes.deleteOne({
    codigo_album: 11
});

use("krisis_db");
db.albumes.deleteMany({
    estado: "borrador"
});

// ==========================================
// VERIFICACIÓN
// ==========================================

use("krisis_db");
db.albumes.countDocuments({});

use("krisis_db");
db.albumes.find({});