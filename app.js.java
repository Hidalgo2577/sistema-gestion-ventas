// app.js

const App = (() => {
    // --- VARIABLES GLOBALES DE ESTADO ---
    let storeName = 'Mi Tienda Online';
    let currencySymbol = localStorage.getItem('currencySymbol') || 'USD'; 
    let products = [];
    let sales = [];
    let activeTab = 'dashboard';
    let messageTimeout = null;
    let nextLocalProductId = 1;
    let nextLocalSaleId = 1;
    
    // Datos del Creador (Mantenidos)
    const CREATOR_NAME = "Carlos E Hidalgo M.";
    const CREATOR_CONTACT = "ingcehidalgo@gmail.com";

    // --- UTILIDADES DE UI (Ventanas/Mensajes/Modal) ---
    const showMessage = (msg, isError = false) => {
        const msgEl = document.getElementById('notification-message');
        msgEl.textContent = msg;
        msgEl.classList.remove('hidden', 'bg-red-500', 'bg-green-500', 'animate-pulse');
        msgEl.classList.add(isError ? 'bg-red-500' : 'bg-green-500', 'animate-pulse');
        clearTimeout(messageTimeout);
        messageTimeout = setTimeout(() => {
            msgEl.classList.add('hidden');
            msgEl.classList.remove('animate-pulse', 'bg-red-500', 'bg-green-500');
            msgEl.textContent = '';
        }, 6000); // Aumentado a 6s para mejor visibilidad
    };

    const closeModal = () => {
        document.getElementById('modal').classList.add('hidden');
    };

    const confirmDeletion = () => {
        return confirm("¿Estás seguro de que quieres eliminar este elemento? Esta acción no se puede deshacer.");
    };

    // **********************************************
    // ******* LÓGICA DE INICIO Y DATOS LOCALES *******
    // **********************************************

    const setupLocalListeners = () => {
        // Cargar Configuración
        currencySymbol = localStorage.getItem('currencySymbol') || 'USD';
        storeName = localStorage.getItem('localStoreName') || 'Mi Tienda Online';
        localStorage.setItem('localStoreName', storeName);

        // Cargar Productos
        products = JSON.parse(localStorage.getItem('localProducts') || '[]');
        
        // Inicializar ejemplo si no hay datos
        if (products.length === 0) {
            products = [
                // Valores iniciales en USD
                { id: 'L-1', name: 'Laptop X10', price: 1200.00, cost: 900.00, stock: 5, sku: 'LPT10' },
                { id: 'L-2', name: 'Mousepad Gamer', price: 25.50, cost: 15.00, stock: 15, sku: 'MPG25' },
            ];
            localStorage.setItem('localProducts', JSON.stringify(products));
        }

        // Calcular el siguiente ID local para productos
        recalculateLocalIds('products');
        
        // Cargar Ventas
        sales = JSON.parse(localStorage.getItem('localSales') || '[]');

        // Calcular el siguiente ID local para ventas
        recalculateLocalIds('sales');
    };

    const recalculateLocalIds = (type) => {
        if (type === 'products') {
            nextLocalProductId = 1;
            if (products.length > 0) {
                const lastId = products.filter(p => p.id.startsWith('L-'))
                                       .map(p => parseInt(p.id.substring(2)))
                                       .reduce((max, current) => Math.max(max, current), 0);
                nextLocalProductId = lastId + 1;
            }
        } else if (type === 'sales') {
            nextLocalSaleId = 1;
            if (sales.length > 0) {
                const lastId = sales.filter(s => s.id.startsWith('S-'))
                                       .map(s => parseInt(s.id.substring(2)))
                                       .reduce((max, current) => Math.max(max, current), 0);
                nextLocalSaleId = lastId + 1;
            }
        }
    };

    const initApp = () => {
        setupLocalListeners();
        renderHeader();
        setActiveView('dashboard');
        showMessage("Modo Local (Offline) activado. Los datos se guardan en el navegador.");
    };

    // **********************************************
    // ******* FUNCIONES DE UTILIDAD *******
    // **********************************************

    const updateLocalStorage = (dataType = 'all') => {
        if (dataType === 'products' || dataType === 'all') {
            localStorage.setItem('localProducts', JSON.stringify(products));
        }
        if (dataType === 'sales' || dataType === 'all') {
            localStorage.setItem('localSales', JSON.stringify(sales));
        }
    };

    const formatCurrency = (amount) => {
        // Usa la configuración regional de Estados Unidos (en-US) para USD por defecto,
        // pero permite que el símbolo sea configurado.
        return new Intl.NumberFormat('en-US', { 
            style: 'currency', 
            currency: currencySymbol, // Aunque el símbolo sea VES o EUR, usa la API para formato
            minimumFractionDigits: 2 
        }).format(amount).replace('USD', currencySymbol).replace('EUR', currencySymbol); // Reemplazar para mayor flexibilidad
    };

    // **********************************************
    // ******* FUNCIONES CRUD (PRODUCTOS) *******
    // **********************************************

    const saveProductLocal = (productData) => {
        const newProduct = {
            id: `L-${nextLocalProductId++}`,
            name: productData.name,
            price: parseFloat(productData.price),
            cost: parseFloat(productData.cost),
            stock: parseInt(productData.stock),
            sku: productData.sku || '',
            createdAt: new Date().toISOString()
        };
        products.push(newProduct);
        updateLocalStorage('products');
        showMessage(`Producto "${newProduct.name}" guardado exitosamente de forma local.`);
        if (activeTab === 'products') {
            updateProductsList();
        }
    };

    const deleteProduct = (id) => {
        if (!confirmDeletion()) return;
        const initialLength = products.length;
        products = products.filter(p => p.id !== id);
        if (products.length < initialLength) {
            updateLocalStorage('products');
            showMessage("Producto eliminado con éxito de forma local.");
            updateProductsList();
        } else {
            showMessage("Error: No se encontró el producto para eliminar.", true);
        }
    };

    const handleAddProduct = () => {
        const name = document.getElementById('product-name').value;
        const price = parseFloat(document.getElementById('product-price').value);
        const cost = parseFloat(document.getElementById('product-cost').value);
        const stock = parseInt(document.getElementById('product-stock').value);
        const sku = document.getElementById('product-sku').value;
        
        if (!name || isNaN(price) || isNaN(cost) || isNaN(stock) || price < 0 || cost < 0 || stock < 0) {
            showMessage("Por favor, rellena todos los campos requeridos con valores válidos (Precio/Costo/Stock >= 0).", true);
            return;
        }

        // VALIDACIÓN MEJORADA: Precio de venta vs. Costo
        if (price < cost) {
             showMessage(`ADVERTENCIA: El precio de venta (${formatCurrency(price)}) es menor que el costo (${formatCurrency(cost)}). Confirma que es correcto.`, true);
             // Permitimos guardar, pero alertamos al usuario para no bloquear la acción.
        }

        saveProductLocal({ name, price, cost, stock, sku });
        document.getElementById('product-form').reset();
    };

    // **********************************************
    // ******* FUNCIONES CRUD (VENTAS) *******
    // **********************************************

    const handleSellProduct = () => {
        const productId = document.getElementById('sale-product-id').value;
        const quantity = parseInt(document.getElementById('sale-quantity').value);
        const salePrice = parseFloat(document.getElementById('sale-price').value);

        const productIndex = products.findIndex(p => p.id === productId);

        if (productIndex === -1) { showMessage("Producto no encontrado.", true); return; }
        if (quantity <= 0 || isNaN(quantity)) { showMessage("La cantidad vendida debe ser mayor a cero.", true); return; }
        if (quantity > products[productIndex].stock) { showMessage(`Stock insuficiente. Disponible: ${products[productIndex].stock}`, true); return; }
        if (salePrice <= 0 || isNaN(salePrice)) { showMessage("El precio de venta debe ser mayor a cero.", true); return; }
        
        const product = products[productIndex];
        const totalSale = quantity * salePrice;
        const profit = quantity * (salePrice - product.cost);

        // 1. Registrar la venta
        const newSale = {
            id: `S-${nextLocalSaleId++}`,
            productId: productId,
            productName: product.name,
            quantity: quantity,
            salePriceUnit: salePrice,
            costPriceUnit: product.cost,
            totalSale: totalSale,
            profit: profit,
            date: new Date().toISOString()
        };
        sales.push(newSale);
        updateLocalStorage('sales');

        // 2. Actualizar el stock
        products[productIndex].stock -= quantity;
        updateLocalStorage('products');

        showMessage(`Venta registrada: ${quantity} x ${product.name} por ${formatCurrency(totalSale)}.`, false);
        document.getElementById('sale-form').reset();
        // Si estamos en la vista de historial o venta, forzar la actualización
        if (activeTab === 'clients') renderClients(); 
        if (activeTab === 'sales') updateSalePrice(); 
    };

    const updateSalePrice = () => {
        const productId = document.getElementById('sale-product-id').value;
        const product = products.find(p => p.id === productId);
        if (product) {
            document.getElementById('sale-price').value = product.price;
            document.getElementById('sale-price-label').textContent = `Precio Unitario Venta (${currencySymbol}):`;
            document.getElementById('sale-quantity-max').textContent = `(Disponible: ${product.stock} unidades. Costo: ${formatCurrency(product.cost)})`;
        } else {
            document.getElementById('sale-price').value = '';
            document.getElementById('sale-quantity-max').textContent = '';
        }
    };


    // **********************************************
    // ******* FUNCIONES DE GRÁFICOS (DASHBOARD) *******
    // **********************************************

    const analyzeSalesData = () => {
        const monthlySales = {}; // { 'YYYY-MM': { sales: 0, profit: 0 } }
        const productPerformance = {}; // { productName: { totalSold: 0, totalRevenue: 0, totalProfit: 0 } }
        let totalProfit = 0;

        sales.forEach(sale => {
            const monthKey = sale.date.substring(0, 7); // YYYY-MM
            
            // 1. Análisis Mensual
            if (!monthlySales[monthKey]) {
                monthlySales[monthKey] = { sales: 0, profit: 0 };
            }
            monthlySales[monthKey].sales += sale.totalSale;
            monthlySales[monthKey].profit += sale.profit;

            // 2. Análisis por Producto
            if (!productPerformance[sale.productName]) {
                productPerformance[sale.productName] = { totalSold: 0, totalRevenue: 0, totalProfit: 0 };
            }
            productPerformance[sale.productName].totalSold += sale.quantity;
            productPerformance[sale.productName].totalRevenue += sale.totalSale;
            productPerformance[sale.productName].totalProfit += sale.profit;
            
            // 3. Ganancia Total Acumulada
            totalProfit += sale.profit;
        });
        
        return { monthlySales, productPerformance, totalProfit };
    };

    const renderCharts = (data) => {
        const { monthlySales, productPerformance, totalProfit } = data;
        
        // Función de formateo para tooltips
        const tooltipFormatter = (context) => {
            let label = context.dataset.label || '';
            if (label) {
                label += ': ';
            }
            if (context.parsed.y !== null) {
                label += formatCurrency(context.parsed.y);
            }
            return label;
        };

        // --- 1. Ventas y Ganancias Mensuales (Gráfico de Barras) ---
        const monthKeys = Object.keys(monthlySales).sort();
        const monthlyRevenue = monthKeys.map(key => monthlySales[key].sales);
        const monthlyProfits = monthKeys.map(key => monthlySales[key].profit);

        const ctxMonthly = document.getElementById('monthlyChart').getContext('2d');
        new Chart(ctxMonthly, {
            type: 'bar',
            data: {
                labels: monthKeys,
                datasets: [
                    {
                        label: `Ingreso Total por Mes (${currencySymbol})`,
                        data: monthlyRevenue,
                        backgroundColor: 'rgba(75, 192, 192, 0.8)',
                        borderColor: 'rgba(75, 192, 192, 1)',
                        borderWidth: 1
                    },
                    {
                        label: `Ganancia Neta por Mes (${currencySymbol})`,
                        data: monthlyProfits,
                        backgroundColor: 'rgba(153, 102, 255, 0.8)',
                        borderColor: 'rgba(153, 102, 255, 1)',
                        borderWidth: 1
                    }
                ]
            },
            options: { 
                responsive: true, 
                plugins: {
                    title: { display: true, text: 'Ventas e Ingresos Netos Mensuales', font: { size: 16 } },
                    tooltip: { callbacks: { label: tooltipFormatter } }
                },
                scales: { 
                    y: { 
                        beginAtZero: true, 
                        title: { display: true, text: `Monto (${currencySymbol})` }
                    } 
                } 
            }
        });


        // --- 2. Ventas por Producto (Top 5) (Gráfico de Torta/Pie) ---
        const sortedProducts = Object.entries(productPerformance)
            .sort(([, a], [, b]) => b.totalRevenue - a.totalRevenue)
            .slice(0, 5); // Top 5
        
        const productLabels = sortedProducts.map(([name]) => name);
        const productRevenues = sortedProducts.map(([, data]) => data.totalRevenue);
        
        const ctxProduct = document.getElementById('productChart').getContext('2d');
        new Chart(ctxProduct, {
            type: 'pie',
            data: {
                labels: productLabels,
                datasets: [{
                    label: `Ingresos por Producto (${currencySymbol})`,
                    data: productRevenues,
                    backgroundColor: [
                        '#4c51bf', '#38b2ac', '#ecc94b', '#ed8936', '#f6ad55'
                    ],
                    hoverOffset: 8
                }]
            },
            options: { 
                responsive: true,
                plugins: {
                    title: { display: true, text: 'Top 5 Productos por Ingreso', font: { size: 16 } },
                    legend: { position: 'right' },
                    tooltip: {
                         callbacks: {
                            label: (context) => {
                                const total = context.dataset.data.reduce((sum, val) => sum + val, 0);
                                const value = context.parsed;
                                const percentage = ((value / total) * 100).toFixed(1) + '%';
                                return `${context.label}: ${formatCurrency(value)} (${percentage})`;
                            }
                        }
                    }
                }
            }
        });

         // --- 3. Ganancia Total Acumulada (Gráfico de Donut) ---
         const totalCost = sales.reduce((sum, s) => sum + (s.quantity * s.costPriceUnit), 0);
         const totalRevenue = sales.reduce((sum, s) => sum + s.totalSale, 0);
         const totalGrossProfit = totalRevenue - totalCost; // Debería ser igual a totalProfit, pero para el gráfico lo calculamos así.

        const ctxTotalProfit = document.getElementById('totalProfitChart').getContext('2d');
        new Chart(ctxTotalProfit, {
            type: 'doughnut',
            data: {
                labels: ['Ganancia Neta Acumulada', 'Costo de Venta Total'],
                datasets: [{
                    label: `Total acumulado (${currencySymbol})`,
                    data: [
                        totalGrossProfit, 
                        totalCost
                    ],
                    backgroundColor: [
                        '#48bb78', // Ganancia (verde)
                        '#f56565'  // Costo (rojo)
                    ],
                    hoverOffset: 8
                }]
            },
            options: { 
                responsive: true,
                plugins: {
                    title: { display: true, text: 'Distribución de Ingresos Totales', font: { size: 16 } },
                    legend: { position: 'right' },
                    tooltip: {
                         callbacks: {
                            label: (context) => {
                                const total = context.dataset.data.reduce((sum, val) => sum + val, 0);
                                const value = context.parsed;
                                const percentage = ((value / total) * 100).toFixed(1) + '%';
                                return `${context.label}: ${formatCurrency(value)} (${percentage})`;
                            }
                        }
                    }
                }
            }
        });
    };

    // **********************************************
    // ******* FUNCIONES DE RESPALDO Y RESTAURACIÓN LOCAL *******
    // **********************************************

    const downloadBackup = () => {
        const backupData = {
            storeName: storeName,
            currencySymbol: currencySymbol, 
            products: products,
            sales: sales,
            exportedAt: new Date().toISOString(),
            appVersion: 'TPV-v1.1-Local-Improved'
        };
        const fileContent = JSON.stringify(backupData, null, 2);
        const fileName = `Backup_Tienda_Local_${new Date().toISOString().substring(0, 10)}.json`;
        
        const blob = new Blob([fileContent], { type: 'application/json' });
        
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = fileName;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
        
        showMessage(`Respaldo descargado como "${fileName}". Guárdalo en un lugar seguro.`);
    };

    const handleRestoreFile = (event) => {
        const file = event.target.files[0];
        if (!file) return;

        const reader = new FileReader();
        reader.onload = (e) => {
            try {
                const data = JSON.parse(e.target.result);
                restoreBackup(data);
            } catch (error) {
                showMessage("Error al leer el archivo. Asegúrate de que es un archivo JSON válido.", true);
            }
        };
        reader.readAsText(file);
    };

    const restoreBackup = (data) => {
         // 1. Verificar la estructura mínima del respaldo
        if (!data || !Array.isArray(data.products) || !Array.isArray(data.sales) || typeof data.storeName !== 'string') {
            showMessage("Estructura de respaldo inválida. El archivo JSON debe contener 'products', 'sales' y 'storeName'.", true);
            return;
        }

        if (!confirm("ATENCIÓN: Esto SOBRESCRIBIRÁ todos los datos de inventario y ventas guardados actualmente en tu navegador. ¿Estás seguro de continuar?")) {
            return;
        }

        try {
            // 2. Sobrescribir los datos en localStorage
            localStorage.setItem('localStoreName', data.storeName);
            localStorage.setItem('currencySymbol', data.currencySymbol || 'USD'); 
            localStorage.setItem('localProducts', JSON.stringify(data.products));
            localStorage.setItem('localSales', JSON.stringify(data.sales));
            
            // 3. ACTUALIZACIÓN CRÍTICA: Recalcular los IDs locales
            products = data.products;
            sales = data.sales;
            recalculateLocalIds('products');
            recalculateLocalIds('sales');


            showMessage("Datos restaurados exitosamente. Recargando la aplicación...");
            
            // 4. Recargar la aplicación para aplicar los cambios
            setTimeout(() => {
                window.location.reload();
            }, 1000); 

        } catch (e) {
            showMessage("Error al intentar guardar los datos restaurados en el navegador.", true);
            console.error("Restore error:", e);
        }
    };


    // **********************************************
    // ******* FUNCIONES DE RENDERIZADO (UI) *******
    // **********************************************

    const renderHeader = () => {
        document.getElementById('store-name-title').textContent = storeName;
        document.getElementById('main-title').textContent = `${storeName} | Gestor TPV`;
        document.getElementById('creator-name-footer').textContent = `Desarrollado por: ${CREATOR_NAME}`;
        document.getElementById('creator-contact-footer').href = `mailto:${CREATOR_CONTACT}`;
        document.getElementById('creator-contact-footer').textContent = CREATOR_CONTACT;
        document.getElementById('mode-indicator').textContent = 'Modo: LOCAL (Offline)';
        document.getElementById('mode-indicator').className = 'text-xs text-gray-500 font-semibold bg-yellow-100 px-2 py-1 rounded';
    };

    const renderDashboard = () => {
        const data = analyzeSalesData();
        const totalProducts = products.length;
        const totalStock = products.reduce((sum, p) => sum + p.stock, 0);
        const totalSalesCount = sales.length;
        const totalRevenue = sales.reduce((sum, s) => sum + s.totalSale, 0);
        const totalNetProfit = data.totalProfit; // Ganancia neta

        document.getElementById('content-area').innerHTML = `
            <h2 class="text-2xl font-bold text-gray-800 mb-6">📊 Panel Principal y Estadísticas</h2>
            <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8 dashboard-grid">
                <div class="bg-white p-6 rounded-xl shadow-lg border-l-4 border-indigo-500">
                    <p class="text-sm font-medium text-gray-500">Total de Productos</p>
                    <p class="text-3xl font-bold text-gray-900 mt-1">${totalProducts}</p>
                </div>
                <div class="bg-white p-6 rounded-xl shadow-lg border-l-4 border-green-500">
                    <p class="text-sm font-medium text-gray-500">Stock Total (Unidades)</p>
                    <p class="text-3xl font-bold text-gray-900 mt-1">${totalStock}</p>
                </div>
                <div class="bg-white p-6 rounded-xl shadow-lg border-l-4 border-yellow-500">
                    <p class="text-sm font-medium text-gray-500">Ventas Registradas</p>
                    <p class="text-3xl font-bold text-gray-900 mt-1">${totalSalesCount}</p>
                </div>
                <div class="bg-white p-6 rounded-xl shadow-lg border-l-4 border-blue-500">
                    <p class="text-sm font-medium text-gray-500">Ganancia Neta Total</p>
                    <p class="text-3xl font-bold text-gray-900 mt-1 text-blue-600">${formatCurrency(totalNetProfit)}</p>
                    <p class="text-sm text-gray-500 mt-1">Ingreso Total: ${formatCurrency(totalRevenue)}</p>
                </div>
            </div>
            
            <h3 class="text-xl font-bold text-gray-700 mb-4">Análisis de Datos</h3>
            <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <div class="bg-white p-6 rounded-xl shadow-md border">
                    <h4 class="font-semibold mb-3 text-center">Gráfico de Ventas Mensuales</h4>
                    <canvas id="monthlyChart"></canvas>
                </div>
                <div class="bg-white p-6 rounded-xl shadow-md border">
                    <h4 class="font-semibold mb-3 text-center">Rendimiento por Producto</h4>
                    <canvas id="productChart"></canvas>
                </div>
                <div class="bg-white p-6 rounded-xl shadow-md border lg:col-span-2 max-w-lg mx-auto">
                    <h4 class="font-semibold mb-3 text-center">Ganancia Total</h4>
                    <canvas id="totalProfitChart"></canvas>
                </div>
            </div>
        `;
        
        if (totalSalesCount > 0) {
            renderCharts(data);
        } else {
            document.getElementById('content-area').innerHTML += '<p class="text-center py-10 text-gray-500">Aún no hay suficientes ventas registradas para generar gráficos.</p>';
        }
    };

    const updateProductsList = () => {
        const listEl = document.getElementById('products-list-table');
        if (!listEl) return;
        
        if (products.length === 0) {
            listEl.innerHTML = '<p class="text-center text-gray-500 py-4">No hay productos en el inventario.</p>';
            return;
        }

        let tableHTML = `
            <div class="overflow-x-auto">
            <table class="min-w-full divide-y divide-gray-200">
            <thead class="bg-gray-50">
            <tr>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Nombre</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">SKU</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Costo (${currencySymbol})</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Precio (${currencySymbol})</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Margen</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Stock</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Acciones</th>
            </tr>
            </thead>
            <tbody class="bg-white divide-y divide-gray-200">
        `;

        products.forEach(p => {
            const margin = p.price - p.cost;
            const marginClass = margin >= 0 ? 'text-blue-600' : 'text-red-600';

            tableHTML += `
                <tr>
                <td class="px-3 py-4 whitespace-nowrap text-sm font-medium text-gray-900">${p.name}</td>
                <td class="px-3 py-4 whitespace-nowrap text-sm text-gray-500">${p.sku || 'N/A'}</td>
                <td class="px-3 py-4 whitespace-nowrap text-sm text-red-600">${formatCurrency(p.cost || 0)}</td>
                <td class="px-3 py-4 whitespace-nowrap text-sm text-green-600">${formatCurrency(p.price || 0)}</td>
                <td class="px-3 py-4 whitespace-nowrap text-sm ${marginClass}">${formatCurrency(margin)}</td>
                <td class="px-3 py-4 whitespace-nowrap text-sm text-gray-800 font-bold">${p.stock}</td>
                <td class="px-3 py-4 whitespace-nowrap text-sm font-medium">
                    <button onclick="App.deleteProduct('${p.id}')" class="text-red-600 hover:text-red-900 ml-2">Eliminar</button>
                </td>
                </tr>
            `;
        });

        tableHTML += `
            </tbody>
            </table>
            </div>
        `;
        listEl.innerHTML = tableHTML;
    };

    const renderProducts = () => {
        document.getElementById('content-area').innerHTML = `
            <h2 class="text-2xl font-bold text-gray-800 mb-6">Inventario / Productos</h2>
            <div class="p-6 border rounded-lg bg-indigo-50 mb-8 shadow-md">
                <h3 class="text-xl font-semibold mb-4 text-indigo-700">Añadir Nuevo Producto (Local)</h3>
                <form id="product-form" onsubmit="event.preventDefault(); App.handleAddProduct();">
                    <div class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-5 gap-4">
                        <input type="text" id="product-name" placeholder="Nombre del Producto" required class="p-2 border rounded-md col-span-1 md:col-span-2">
                        <input type="text" id="product-sku" placeholder="SKU / Código" class="p-2 border rounded-md">
                        <input type="number" id="product-cost" placeholder="Costo al Mayor (${currencySymbol})" step="0.01" min="0" required class="p-2 border rounded-md">
                        <input type="number" id="product-price" placeholder="Precio Venta (${currencySymbol})" step="0.01" min="0" required class="p-2 border rounded-md">
                        <input type="number" id="product-stock" placeholder="Stock Inicial" min="0" required class="p-2 border rounded-md">
                    </div>
                    <button type="submit" class="mt-4 bg-indigo-600 text-white font-semibold py-2 px-4 rounded-lg hover:bg-indigo-700 transition duration-200 w-full md:w-auto">
                        Guardar Producto Local
                    </button>
                </form>
            </div>
            <div class="bg-white p-4 rounded-lg shadow-md">
                <h3 class="text-xl font-semibold mb-4">Lista de Productos Locales</h3>
                <div id="products-list-table">
                    <p class="text-center text-gray-500">Cargando productos...</p>
                </div>
            </div>
        `;
        updateProductsList();
    };
    
    const renderSales = () => {
        const productOptions = products.map(p => 
            `<option value="${p.id}" data-price="${p.price}" ${p.stock === 0 ? 'disabled' : ''}>
                ${p.name} - ${formatCurrency(p.price)} ${p.stock === 0 ? '(AGOTADO)' : `(Stock: ${p.stock})`}
            </option>`
        ).join('');

        document.getElementById('content-area').innerHTML = `
            <h2 class="text-2xl font-bold text-gray-800 mb-6">🛒 Registrar Nueva Venta</h2>
            <div class="p-6 border rounded-lg bg-green-50 mb-8 shadow-md">
                <h3 class="text-xl font-semibold mb-4 text-green-700">Detalles de la Transacción</h3>
                <form id="sale-form" onsubmit="event.preventDefault(); App.handleSellProduct();">
                    <div class="grid grid-cols-1 md:grid-cols-4 gap-4">
                        <div class="col-span-1 md:col-span-2">
                            <label for="sale-product-id" class="block text-sm font-medium text-gray-700">Producto a Vender:</label>
                            <select id="sale-product-id" onchange="App.updateSalePrice()" required class="mt-1 p-2 border rounded-md w-full">
                                <option value="" disabled selected>-- Selecciona un producto --</option>
                                ${productOptions}
                            </select>
                        </div>

                        <div>
                            <label for="sale-quantity" class="block text-sm font-medium text-gray-700">Cantidad Vendida:</label>
                            <input type="number" id="sale-quantity" placeholder="Unidades" min="1" required class="mt-1 p-2 border rounded-md w-full">
                            <p id="sale-quantity-max" class="text-xs text-gray-500 mt-1"> (Disponible: 0 unidades)</p>
                        </div>
                        
                        <div>
                            <label for="sale-price" class="block text-sm font-medium text-gray-700" id="sale-price-label">Precio Unitario Venta (${currencySymbol}):</label>
                            <input type="number" id="sale-price" placeholder="Precio" step="0.01" min="0" required class="mt-1 p-2 border rounded-md w-full">
                        </div>

                    </div>
                    <button type="submit" class="mt-6 bg-green-600 text-white font-semibold py-3 px-6 rounded-lg hover:bg-green-700 transition duration-200 w-full md:w-auto shadow-lg">
                        Registrar Venta y Descontar Stock
                    </button>
                </form>
            </div>
        `;
        if (products.length > 0) {
            document.getElementById('sale-product-id').selectedIndex = 1; 
            updateSalePrice();
        }
    };

    const renderClients = () => {
        const data = analyzeSalesData();
        const totalRevenue = sales.reduce((sum, s) => sum + s.totalSale, 0);
        const totalProfit = data.totalProfit;
        
        let salesTableHTML = `
            <div class="overflow-x-auto">
            <table class="min-w-full divide-y divide-gray-200">
            <thead class="bg-gray-50">
            <tr>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Fecha</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Producto</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Cant.</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Costo Unit.</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">P. Venta Unit.</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Total Venta</th>
                <th class="px-3 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Ganancia Neta</th>
            </tr>
            </thead>
            <tbody class="bg-white divide-y divide-gray-200">
        `;

        if (sales.length === 0) {
             salesTableHTML += `<tr><td colspan="7" class="p-4 text-center text-gray-500">No hay ventas registradas.</td></tr>`;
        } else {
            sales.sort((a, b) => new Date(b.date) - new Date(a.date)).forEach(s => {
                salesTableHTML += `
                    <tr>
                    <td class="px-3 py-4 whitespace-nowrap text-sm text-gray-500">${new Date(s.date).toLocaleDateString('es-ES')}</td>
                    <td class="px-3 py-4 whitespace-nowrap text-sm font-medium text-gray-900">${s.productName}</td>
                    <td class="px-3 py-4 whitespace-nowrap text-sm text-gray-800 font-bold">${s.quantity}</td>
                    <td class="px-3 py-4 whitespace-nowrap text-sm text-red-600">${formatCurrency(s.costPriceUnit || 0)}</td>
                    <td class="px-3 py-4 whitespace-nowrap text-sm text-green-600">${formatCurrency(s.salePriceUnit || 0)}</td>
                    <td class="px-3 py-4 whitespace-nowrap text-sm text-green-800 font-extrabold">${formatCurrency(s.totalSale || 0)}</td>
                    <td class="px-3 py-4 whitespace-nowrap text-sm ${s.profit > 0 ? 'text-blue-600' : 'text-red-600'} font-semibold">${formatCurrency(s.profit || 0)}</td>
                    </tr>
                `;
            });
        }
        salesTableHTML += `</tbody></table></div>`;

        document.getElementById('content-area').innerHTML = `
            <h2 class="text-2xl font-bold text-gray-800 mb-6">🧾 Historial de Ventas</h2>
            
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4 bg-indigo-50 p-4 rounded-lg mb-6">
                <p class="font-semibold">Ingreso Total Bruto: <span class="text-green-700">${formatCurrency(totalRevenue)}</span></p>
                <p class="font-semibold">Ganancia Total Neta: <span class="text-blue-700">${formatCurrency(totalProfit)}</span></p>
            </div>
            
            <h3 class="text-xl font-semibold mb-4">Registro de Transacciones (${sales.length} total)</h3>
            ${salesTableHTML}
        `;
    };
    
    const saveStoreName = () => {
        const newName = document.getElementById('store-name-input').value.trim();
        if (newName) {
            storeName = newName;
            localStorage.setItem('localStoreName', storeName);
            renderHeader();
            showMessage("Nombre de la tienda actualizado.");
            document.getElementById('current-store-name').textContent = storeName;
        }
    };

    const saveCurrency = () => {
        const newSymbol = document.getElementById('currency-symbol-input').value.trim().toUpperCase();
        if (newSymbol) {
            currencySymbol = newSymbol;
            localStorage.setItem('currencySymbol', currencySymbol);
            showMessage(`Símbolo de moneda actualizado a ${currencySymbol}.`);
            document.getElementById('current-currency-symbol').textContent = currencySymbol;
            renderContent(); 
        }
    };

    const renderSettings = () => {
        document.getElementById('content-area').innerHTML = `
            <h2 class="text-2xl font-bold text-gray-800 mb-6">⚙️ Configuración del Sistema</h2>

            <div class="mb-8 p-4 border rounded-lg bg-gray-50">
                <h3 class="text-xl font-semibold mb-3">Nombre de la Tienda</h3>
                <p class="text-gray-600 mb-2">Actual: <span id="current-store-name" class="font-bold">${storeName}</span></p>
                <div class="flex space-x-2">
                    <input type="text" id="store-name-input" value="${storeName}" class="flex-grow p-2 border rounded-md" placeholder="Nuevo nombre de la tienda">
                    <button onclick="App.saveStoreName()" class="bg-indigo-500 text-white font-semibold py-2 px-4 rounded-lg hover:bg-indigo-600">Guardar</button>
                </div>
            </div>
            
            <div class="mb-8 p-4 border rounded-lg bg-indigo-50">
                <h3 class="text-xl font-semibold mb-3">Moneda</h3>
                <p class="text-gray-600 mb-2">Símbolo actual: <span id="current-currency-symbol" class="font-bold">${currencySymbol}</span> (ej. USD, VES, EUR)</p>
                <div class="flex space-x-2">
                    <input type="text" id="currency-symbol-input" value="${currencySymbol}" class="p-2 border rounded-md" placeholder="Nuevo Símbolo (ej. USD)" maxlength="5">
                    <button onclick="App.saveCurrency()" class="bg-indigo-500 text-white font-semibold py-2 px-4 rounded-lg hover:bg-indigo-600">Guardar Moneda</button>
                </div>
            </div>
        `;
    };

    const renderDrive = () => {
         document.getElementById('content-area').innerHTML = `
            <h2 class="text-2xl font-bold text-gray-800 mb-6">💾 Respaldo y Restauración Local</h2>

            <div class="bg-white p-6 rounded-xl shadow-lg border-t-4 border-green-500 mb-8 text-center">
                <h3 class="text-xl font-semibold mb-4 text-green-700">Descargar Respaldo de Datos (Backup)</h3>
                <p class="text-gray-600 mb-4">Descarga un archivo JSON con todos tus datos (Productos, Ventas y Configuración) al almacenamiento local de tu dispositivo.</p>
                <button onclick="App.downloadBackup()" class="bg-green-600 text-white font-bold py-3 px-6 rounded-lg hover:bg-green-700 shadow-lg">
                    ⬇️ Descargar Archivo JSON de Respaldo
                </button>
            </div>

            <div class="bg-white p-6 rounded-xl shadow-lg border-t-4 border-red-500">
                <h3 class="text-xl font-semibold mb-4 text-red-700">Restaurar Datos (Cargar Backup)</h3>
                <p class="text-gray-600 mb-4 font-bold text-lg bg-red-100 p-2 rounded">¡Advertencia! Esta acción reemplazará permanentemente tus datos actuales en el navegador.</p>
                
                <label for="restore-file-input" class="block text-sm font-medium text-gray-700 mb-2">Selecciona un archivo de respaldo JSON:</label>
                <input type="file" id="restore-file-input" accept=".json" onchange="App.handleRestoreFile(event)" class="w-full p-2 border rounded-md">
                
                <p class="mt-4 text-sm text-gray-600">Archivos permitidos: <span class="font-mono bg-gray-200 px-1 rounded">.json</span></p>
            </div>
        `;
    };
    
    // --- FUNCIÓN PRINCIPAL DE VISTAS ---
    const setActiveView = (tab) => {
        activeTab = tab;
        renderContent();
        renderHeader();

        document.querySelectorAll('.tab-button').forEach(btn => {
            const isActive = btn.dataset.tab === activeTab;
            btn.classList.toggle('bg-indigo-600', isActive);
            btn.classList.toggle('text-white', isActive);
            btn.classList.toggle('bg-gray-200', !isActive);
            btn.classList.toggle('text-gray-800', !isActive);
        });
    };

    const renderContent = () => {
        // Asegúrate de destruir gráficos anteriores
        Chart.getChart('monthlyChart')?.destroy();
        Chart.getChart('productChart')?.destroy();
        Chart.getChart('totalProfitChart')?.destroy();
        
        switch (activeTab) {
            case 'dashboard': renderDashboard(); break;
            case 'products': renderProducts(); break;
            case 'sales': renderSales(); break; 
            case 'clients': renderClients(); break; 
            case 'settings': renderSettings(); break;
            case 'drive': renderDrive(); break; 
            default: renderDashboard();
        }
    };

    // **********************************************
    // ******* INICIALIZACIÓN *******
    // **********************************************
    window.onload = initApp;

    // **********************************************
    // ******* EXPORTACIONES GLOBALES (Punto de entrada) *******
    // **********************************************
    return {
        setActiveView,
        handleAddProduct,
        deleteProduct,
        saveStoreName,
        saveCurrency,
        handleSellProduct,
        updateSalePrice,
        downloadBackup,
        handleRestoreFile,
        restoreBackup,
        closeModal,
        confirmDeletion 
    };
})();