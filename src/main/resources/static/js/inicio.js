
document.addEventListener("DOMContentLoaded", () => {

    const header = document.querySelector(".site-header");
    const menuButton = document.querySelector(".menu-toggle");
    const nav = document.querySelector(".main-nav");
    const backToTop = document.querySelector(".back-to-top");
    const year = document.getElementById("current-year");

    // Actualizar automáticamente el año del pie de página
    if (year) {
        year.textContent = new Date().getFullYear();
    }

    // ==========================================
    // MENÚ RESPONSIVE PARA DISPOSITIVOS MÓVILES
    // ==========================================

    if (menuButton && nav) {

        menuButton.addEventListener("click", () => {

            const isOpen =
                menuButton.getAttribute("aria-expanded") === "true";

            menuButton.setAttribute(
                "aria-expanded",
                String(!isOpen)
            );

            menuButton.setAttribute(
                "aria-label",
                isOpen ? "Abrir menú" : "Cerrar menú"
            );

            nav.classList.toggle("open", !isOpen);

        });

        // Cerrar menú al seleccionar una opción
        nav.querySelectorAll("a").forEach(link => {

            link.addEventListener("click", () => {

                nav.classList.remove("open");

                menuButton.setAttribute(
                    "aria-expanded",
                    "false"
                );

                menuButton.setAttribute(
                    "aria-label",
                    "Abrir menú"
                );

            });

        });

        // Cerrar menú al presionar Escape
        document.addEventListener("keydown", event => {

            if (event.key === "Escape") {

                nav.classList.remove("open");

                menuButton.setAttribute(
                    "aria-expanded",
                    "false"
                );

                menuButton.setAttribute(
                    "aria-label",
                    "Abrir menú"
                );

            }

        });

    }

    // ==========================================
    // ANIMACIONES AL DESPLAZARSE POR LA PÁGINA
    // ==========================================

    const revealItems = document.querySelectorAll(".reveal");

    if ("IntersectionObserver" in window) {

        const observer = new IntersectionObserver(
            (entries, currentObserver) => {

                entries.forEach(entry => {

                    if (entry.isIntersecting) {

                        entry.target.classList.add("is-visible");

                        currentObserver.unobserve(entry.target);

                    }

                });

            },
            {
                threshold: 0.12,
                rootMargin: "0px 0px -35px 0px"
            }
        );

        revealItems.forEach(item => {
            observer.observe(item);
        });

    } else {

        revealItems.forEach(item => {
            item.classList.add("is-visible");
        });

    }

    // ==========================================
    // EFECTOS DEL ENCABEZADO AL HACER SCROLL
    // ==========================================

    const updateScrollUI = () => {

        const scrolled = window.scrollY > 24;

        if (header) {
            header.classList.toggle("scrolled", scrolled);
        }

        // Mostrar botón para volver arriba
        if (backToTop) {

            backToTop.classList.toggle(
                "visible",
                window.scrollY > 500
            );

        }

    };

    updateScrollUI();

    window.addEventListener(
        "scroll",
        updateScrollUI,
        { passive: true }
    );

    // ==========================================
    // BOTÓN VOLVER ARRIBA
    // ==========================================

    if (backToTop) {

        backToTop.addEventListener("click", () => {

            window.scrollTo({
                top: 0,
                behavior: "smooth"
            });

        });

    }

    // ==========================================
    // RESALTAR SECCIÓN ACTUAL EN EL MENÚ
    // ==========================================

    const sections = document.querySelectorAll(
        "main section[id]"
    );

    if (
        "IntersectionObserver" in window &&
        sections.length
    ) {

        const sectionObserver = new IntersectionObserver(
            entries => {

                entries.forEach(entry => {

                    if (entry.isIntersecting && nav) {

                        nav.querySelectorAll(".nav-link").forEach(link => {

                            link.classList.toggle(
                                "active",
                                link.getAttribute("href") ===
                                `#${entry.target.id}`
                            );

                        });

                    }

                });

            },
            {
                rootMargin: "-30% 0px -60% 0px"
            }
        );

        sections.forEach(section => {
            sectionObserver.observe(section);
        });

    }

});
