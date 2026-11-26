
document.addEventListener("DOMContentLoaded", () => {

    const formulario = document.getElementById("mario-formulario");
    const entrada = document.getElementById("mario-entrada");
    const mensajes = document.getElementById("mario-mensajes");
    const enviar = document.getElementById("mario-enviar");

    const historial = document.getElementById("mario-historial");
    const nuevaConversacion = document.getElementById(
        "mario-nueva-conversacion"
    );

    if (!formulario || !entrada || !mensajes || !enviar) {
        console.error("No se encontraron los elementos principales de Mario.");
        return;
    }

    const csrfToken = document.querySelector(
        'meta[name="_csrf"]'
    )?.content;

    const csrfHeader = document.querySelector(
        'meta[name="_csrf_header"]'
    )?.content;

    let conversacionActual = null;
    let cargando = false;

    function obtenerHeaders() {
        const headers = {
            "Content-Type": "application/json"
        };

        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        return headers;
    }

    async function solicitar(url, opciones = {}) {
        const respuesta = await fetch(url, {
            ...opciones,
            headers: {
                ...obtenerHeaders(),
                ...(opciones.headers || {})
            }
        });

        if (!respuesta.ok) {
            let mensaje = "No fue posible completar la solicitud.";

            try {
                const datos = await respuesta.json();
                mensaje = datos.respuesta || datos.message || mensaje;
            } catch (error) {
                // Respuesta sin JSON.
            }

            throw new Error(mensaje);
        }

        if (respuesta.status === 204) {
            return null;
        }

        return respuesta.json();
    }

    // DESPLAZAR ÚNICAMENTE EL PANEL DE MENSAJES
    function bajarChat() {
        mensajes.scrollTop = mensajes.scrollHeight;
    }

    // RENDERIZAR LA RESPUESTA DE MARIO
    function renderizarMarkdown(contenedor, texto) {

        if (window.marked && window.DOMPurify) {

            const html = window.marked.parse(texto, {
                gfm: true,
                breaks: true
            });

            contenedor.innerHTML = window.DOMPurify.sanitize(html);

            // Envolver tablas para permitir desplazamiento horizontal.
            contenedor.querySelectorAll("table").forEach(tabla => {

                if (tabla.parentElement.classList.contains("tabla-contenedor")) {
                    return;
                }

                const envoltorio = document.createElement("div");
                envoltorio.className = "tabla-contenedor";

                tabla.parentNode.insertBefore(envoltorio, tabla);
                envoltorio.appendChild(tabla);
            });

            // Renderizar fórmulas matemáticas.
            if (window.renderMathInElement) {
                window.renderMathInElement(contenedor, {
                    delimiters: [
                        {left: "$$", right: "$$", display: true},
                        {left: "\\[", right: "\\]", display: true},
                        {left: "\\(", right: "\\)", display: false}
                    ],
                    throwOnError: false
                });
            }

        } else {
            contenedor.textContent = texto;
        }
    }

    // AGREGAR MENSAJE
    function agregarMensaje(texto, tipo) {

        const bienvenida = document.getElementById("mario-bienvenida");

        if (bienvenida) {
            bienvenida.remove();
        }

        const elemento = document.createElement("div");

        elemento.className =
            "mario-mensaje " +
            (tipo === "usuario" ? "mario-usuario" : "mario-ia");

        if (tipo === "usuario") {

            elemento.textContent = texto;

        } else {

            const contenido = document.createElement("div");
            contenido.className = "markdown-contenido";

            renderizarMarkdown(contenido, texto);

            elemento.appendChild(contenido);
        }

        mensajes.appendChild(elemento);
        bajarChat();

        return elemento;
    }

    // MOSTRAR BIENVENIDA
    function mostrarBienvenida() {

        mensajes.innerHTML = "";

        const bienvenida = document.createElement("div");
        bienvenida.className = "bienvenida";
        bienvenida.id = "mario-bienvenida";

        const titulo = document.createElement("h3");
        titulo.textContent = "¡Hola! Soy Mario";

        const descripcion = document.createElement("p");
        descripcion.textContent =
            "Estoy aquí para ayudarte a comprender la estadística. " +
            "¿Qué tema quieres aprender hoy?";

        bienvenida.appendChild(titulo);
        bienvenida.appendChild(descripcion);

        mensajes.appendChild(bienvenida);
    }

    function limpiarChat() {
        mostrarBienvenida();
    }

    function obtenerContenido(mensaje) {
        return mensaje.contenido || mensaje.texto || "";
    }

    // MOSTRAR CONVERSACIÓN
    function mostrarConversacion(conversacion) {

        mensajes.innerHTML = "";

        const lista = conversacion.mensajes || [];

        if (lista.length === 0) {
            mostrarBienvenida();
            return;
        }

        lista.forEach(mensaje => {

            const rol = (mensaje.rol || "").toLowerCase();

            const tipo =
                rol === "usuario" || rol === "user"
                    ? "usuario"
                    : "ia";

            agregarMensaje(
                obtenerContenido(mensaje),
                tipo
            );
        });

        bajarChat();
    }

    // ACTUALIZAR SELECCIÓN DEL HISTORIAL
    function actualizarSeleccionHistorial(id) {

        if (!historial) return;

        historial.querySelectorAll(".mario-conversacion-item")
            .forEach(elemento => {

                elemento.classList.toggle(
                    "activa",
                    elemento.dataset.id === String(id)
                );

            });
    }

    // CARGAR HISTORIAL
    async function cargarHistorial() {

        if (!historial) return;

        historial.innerHTML = "";

        try {

            const conversaciones = await solicitar(
                "/api/mario/conversaciones"
            );

            if (!Array.isArray(conversaciones) || conversaciones.length === 0) {

                const vacio = document.createElement("p");
                vacio.className = "mario-historial-vacio";
                vacio.textContent = "Todavía no tienes conversaciones.";

                historial.appendChild(vacio);
                return;
            }

            conversaciones.forEach(conversacion => {

                const elemento = document.createElement("button");

                elemento.type = "button";
                elemento.className = "mario-conversacion-item";
                elemento.dataset.id = conversacion.id;

                elemento.textContent =
                    conversacion.titulo || "Nueva conversación";

                elemento.addEventListener("click", () => {
                    abrirConversacion(conversacion.id);
                });

                historial.appendChild(elemento);
            });

            actualizarSeleccionHistorial(conversacionActual);

        } catch (error) {

            console.error("Error cargando historial:", error);

            const aviso = document.createElement("p");
            aviso.className = "mario-historial-vacio";
            aviso.textContent = "No se pudo cargar el historial.";

            historial.appendChild(aviso);
        }
    }

    // ABRIR CONVERSACIÓN ANTERIOR
    async function abrirConversacion(id) {

        if (!id || cargando) return;

        cargando = true;

        try {

            const conversacion = await solicitar(
                `/api/mario/conversaciones/${encodeURIComponent(id)}`
            );

            conversacionActual = conversacion.id;

            mostrarConversacion(conversacion);
            actualizarSeleccionHistorial(conversacionActual);

            entrada.focus();

        } catch (error) {

            console.error("Error abriendo conversación:", error);
            agregarMensaje(error.message, "ia");

        } finally {
            cargando = false;
        }
    }

    // CREAR NUEVA CONVERSACIÓN
    async function crearConversacion() {

        if (cargando) return;

        cargando = true;

        try {

            const conversacion = await solicitar(
                "/api/mario/conversaciones",
                {
                    method: "POST",
                    body: JSON.stringify({})
                }
            );

            conversacionActual = conversacion.id;

            limpiarChat();

            await cargarHistorial();

            actualizarSeleccionHistorial(conversacionActual);

            entrada.focus();

        } catch (error) {

            console.error("Error creando conversación:", error);
            agregarMensaje(error.message, "ia");

        } finally {
            cargando = false;
        }
    }

    // ENVIAR PREGUNTA
    formulario.addEventListener("submit", async evento => {

        evento.preventDefault();

        const pregunta = entrada.value.trim();

        if (!pregunta || enviar.disabled || cargando) return;

        enviar.disabled = true;

        agregarMensaje(pregunta, "usuario");

        entrada.value = "";

        const esperando = agregarMensaje(
            "Mario está pensando...",
            "ia"
        );

        try {

            // Crear conversación si no existe.
            if (!conversacionActual) {

                const nueva = await solicitar(
                    "/api/mario/conversaciones",
                    {
                        method: "POST",
                        body: JSON.stringify({})
                    }
                );

                conversacionActual = nueva.id;
            }

            // Enviar pregunta.
            const respuesta = await solicitar(
                `/api/mario/conversaciones/${encodeURIComponent(conversacionActual)}/mensajes`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        mensaje: pregunta
                    })
                }
            );

            esperando.remove();

            agregarMensaje(
                respuesta.respuesta || respuesta.mensaje || "",
                "ia"
            );

            await cargarHistorial();

            actualizarSeleccionHistorial(conversacionActual);

        } catch (error) {

            esperando.remove();

            agregarMensaje(
                error.message || "No fue posible conectar con Mario.",
                "ia"
            );

            console.error("Error enviando mensaje:", error);

        } finally {

            enviar.disabled = false;
            entrada.focus();
        }
    });

    // BOTÓN NUEVA CONVERSACIÓN
    if (nuevaConversacion) {
        nuevaConversacion.addEventListener("click", crearConversacion);
    }

    // INICIAR APLICACIÓN
    async function iniciarMario() {

        await cargarHistorial();

        try {

            const conversaciones = await solicitar(
                "/api/mario/conversaciones"
            );

            if (Array.isArray(conversaciones) && conversaciones.length > 0) {

                await abrirConversacion(conversaciones[0].id);

            } else {

                conversacionActual = null;
                mostrarBienvenida();
            }

        } catch (error) {

            console.error("Error iniciando Mario:", error);
            mostrarBienvenida();
        }

        entrada.focus();
    }

    iniciarMario();

});
