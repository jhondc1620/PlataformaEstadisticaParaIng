const foroBase = document.querySelector(
    'meta[name="foro-base"]'
).content;

const csrfToken = document.querySelector(
    'meta[name="_csrf"]'
).content;

const csrfHeader = document.querySelector(
    'meta[name="_csrf_header"]'
).content;

async function enviarModeracion(url, datos = {}) {

    const parametros = new URLSearchParams(datos);

    const respuesta = await fetch(url, {
        method: "POST",
        headers: {
            [csrfHeader]: csrfToken,
            "Content-Type": "application/x-www-form-urlencoded"
        },
        body: parametros
    });

    const resultado = await respuesta.json();

    if (!respuesta.ok || !resultado.success) {
        throw new Error(resultado.error || "No se pudo completar la operación.");
    }

    return resultado;
}

// EDITAR PREGUNTA
async function editarPregunta(id) {

    const titulo = prompt("Nuevo título de la pregunta:");
    if (titulo === null) return;

    const contenido = prompt("Nuevo contenido de la pregunta:");
    if (contenido === null) return;

    const categoria = prompt("Nueva categoría:");
    if (categoria === null) return;

    try {
        await enviarModeracion(
            `${foroBase}/preguntas/${encodeURIComponent(id)}/editar`,
            { titulo, contenido, categoria }
        );

        alert("Pregunta actualizada correctamente.");
        location.reload();

    } catch (error) {
        alert(error.message);
    }
}

// ELIMINAR PREGUNTA
function eliminarPregunta(id) {

    if (!confirm(
        "¿Estás seguro de eliminar esta pregunta y todas sus respuestas?"
    )) return;

    enviarFormulario(
        `${foroBase}/preguntas/${encodeURIComponent(id)}/eliminar`
    );
}

// ANCLAR / DESANCLAR PREGUNTA
async function anclarPregunta(id) {

    try {
        const resultado = await enviarModeracion(
            `${foroBase}/preguntas/${encodeURIComponent(id)}/anclar`
        );

        alert(
            resultado.anclada
                ? "Pregunta anclada correctamente."
                : "Pregunta desanclada correctamente."
        );

        location.reload();

    } catch (error) {
        alert(error.message);
    }
}

// ANCLAR / DESANCLAR RESPUESTA
async function anclarRespuesta(preguntaId, respuestaId) {

    try {
        const resultado = await enviarModeracion(
            `${foroBase}/preguntas/${encodeURIComponent(preguntaId)}/respuestas/${encodeURIComponent(respuestaId)}/anclar`
        );

        alert(
            resultado.anclada
                ? "Respuesta anclada correctamente."
                : "Respuesta desanclada correctamente."
        );

        location.reload();

    } catch (error) {
        alert(error.message);
    }
}

// ELIMINAR PREGUNTA O RESPUESTA MEDIANTE FORMULARIO
function enviarFormulario(url) {

    const formulario = document.createElement("form");

    formulario.method = "POST";
    formulario.action = url;

    const token = document.createElement("input");
    token.type = "hidden";
    token.name = document.querySelector(
        'meta[name="_csrf_parameter"]'
    )?.content || "_csrf";

    token.value = csrfToken;

    formulario.appendChild(token);
    document.body.appendChild(formulario);

    formulario.submit();
}

// ELIMINAR RESPUESTA
function eliminarRespuesta(preguntaId, respuestaId) {

    if (!confirm(
        "¿Deseas eliminar esta respuesta?"
    )) return;

    enviarFormulario(
        `${foroBase}/preguntas/${encodeURIComponent(preguntaId)}/respuestas/${encodeURIComponent(respuestaId)}/eliminar`
    );
}
