document.addEventListener("DOMContentLoaded", () => {

    const boton = document.getElementById("mario-boton");
    const chat = document.getElementById("mario-chat");
    const cerrar = document.getElementById("mario-cerrar");
    const formulario = document.getElementById("mario-formulario");
    const entrada = document.getElementById("mario-entrada");
    const mensajes = document.getElementById("mario-mensajes");
    const enviar = document.getElementById("mario-enviar");

    const csrfToken =
        document.querySelector('meta[name="_csrf"]')?.content;

    const csrfHeader =
        document.querySelector('meta[name="_csrf_header"]')?.content;

    boton.addEventListener("click", () => {
        chat.classList.add("abierto");
        boton.style.display = "none";
        entrada.focus();
    });

    cerrar.addEventListener("click", () => {
        chat.classList.remove("abierto");
        boton.style.display = "block";
    });

    function agregarMensaje(texto, tipo) {

        const elemento = document.createElement("div");

        elemento.className =
            "mario-mensaje " +
            (tipo === "usuario" ? "mario-usuario" : "mario-ia");

        elemento.textContent = texto;

        mensajes.appendChild(elemento);
        mensajes.scrollTop = mensajes.scrollHeight;

        return elemento;
    }

    formulario.addEventListener("submit", async (evento) => {

        evento.preventDefault();

        const pregunta = entrada.value.trim();

        if (!pregunta) return;

        agregarMensaje(pregunta, "usuario");

        entrada.value = "";
        enviar.disabled = true;

        const esperando = agregarMensaje(
            "Mario está escribiendo...",
            "ia"
        );

        try {

            const headers = {
                "Content-Type": "application/json"
            };

            if (csrfToken && csrfHeader) {
                headers[csrfHeader] = csrfToken;
            }

            const response = await fetch("/api/mario/preguntar", {
                method: "POST",
                headers: headers,
                body: JSON.stringify({
                    mensaje: pregunta
                })
            });

            const data = await response.json();

            esperando.remove();

            if (!response.ok) {
                throw new Error(
                    data.respuesta || "No se pudo obtener respuesta."
                );
            }

            agregarMensaje(data.respuesta, "ia");

        } catch (error) {

            esperando.remove();

            agregarMensaje(
                error.message || "Error de conexión.",
                "ia"
            );

        } finally {

            enviar.disabled = false;
            entrada.focus();
        }
    });
});