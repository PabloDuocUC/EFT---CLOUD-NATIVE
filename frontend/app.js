const cfg = window.APP_CONFIG;
const clienteMsal = new msal.PublicClientApplication({
  auth: { clientId: cfg.clientId, authority: cfg.authority, redirectUri: cfg.redirectUri },
  cache: { cacheLocation: "sessionStorage" }
});
const clp = new Intl.NumberFormat("es-CL", { style: "currency", currency: "CLP" });
const $ = (id) => document.getElementById(id);
let cuenta = null;

// Token de Azure (id_token) que se envia como Bearer al API Gateway
async function token() {
  const r = await clienteMsal.acquireTokenSilent({ scopes: ["openid", "profile"], account: cuenta });
  return r.idToken;
}

async function api(metodo, ruta, cuerpo) {
  const resp = await fetch(cfg.apiUrl + ruta, {
    method: metodo,
    headers: { "Authorization": "Bearer " + await token(), "Content-Type": "application/json" },
    body: cuerpo ? JSON.stringify(cuerpo) : undefined
  });
  const datos = await resp.json().catch(() => ({}));
  if (!resp.ok) throw new Error(datos.error || datos.message || "Error " + resp.status);
  return datos;
}

function mostrarError(e) { $("mensaje").textContent = e.message; }

async function cargarEventos() {
  const eventos = await api("GET", "/api/eventos");
  $("tablaEventos").innerHTML = eventos.map(e => `
    <tr>
      <td>${e.nombre}</td><td>${e.fecha}</td><td>${clp.format(e.precio)}</td>
      <td><input type="number" id="cant-${e.id}" min="1" max="10" value="1"></td>
      <td><button onclick="comprar(${e.id})">Comprar</button></td>
    </tr>`).join("");
}

async function comprar(eventoId) {
  try {
    $("mensaje").textContent = "";
    const cantidad = Number($("cant-" + eventoId).value);
    const r = await api("POST", "/api/compras", { eventoId, cantidad });
    $("detalleResumen").innerHTML = `
      <dt>Evento</dt><dd>${r.evento}</dd>
      <dt>Fecha</dt><dd>${r.fecha}</dd>
      <dt>Entradas</dt><dd>${r.cantidad}</dd>
      <dt>Precio unitario</dt><dd>${clp.format(r.precioUnitario)}</dd>
      <dt>Total</dt><dd>${clp.format(r.total)}</dd>
      <dt>Estado</dt><dd>${r.estado}</dd>`;
    $("resumen").classList.remove("oculto");
  } catch (e) { mostrarError(e); }
}

async function iniciar() {
  const cuentas = clienteMsal.getAllAccounts();
  if (cuentas.length === 0) return;
  cuenta = cuentas[0];
  const roles = cuenta.idTokenClaims.roles || [];
  $("usuario").textContent = `${cuenta.username} (${roles.join(", ")})`;
  $("btnLogin").classList.add("oculto");
  $("btnLogout").classList.remove("oculto");
  $("contenido").classList.remove("oculto");
  if (roles.includes("admin")) $("panelAdmin").classList.remove("oculto");
  try { await cargarEventos(); } catch (e) { mostrarError(e); }
}

$("btnLogin").onclick = async () => {
  await clienteMsal.loginPopup({ scopes: ["openid", "profile"], prompt: "select_account" });
  iniciar();
};
$("btnLogout").onclick = () => clienteMsal.logoutPopup({ account: cuenta }).then(() => location.reload());

$("formEvento").onsubmit = async (ev) => {
  ev.preventDefault();
  try {
    await api("POST", "/api/eventos", { nombre: $("nombre").value, fecha: $("fecha").value, precio: Number($("precio").value) });
    ev.target.reset();
    await cargarEventos();
  } catch (e) { mostrarError(e); }
};
const salida = (d) => $("salidaAdmin").textContent = JSON.stringify(d, null, 2);
$("btnEstado").onclick = () => api("GET", "/api/cola/estado").then(salida).catch(mostrarError);
$("btnConsumir").onclick = () => api("POST", "/api/cola/consumir").then(salida).catch(mostrarError);
$("btnHistorial").onclick = () => api("GET", "/api/compras/historial").then(salida).catch(mostrarError);

clienteMsal.initialize().then(iniciar);
