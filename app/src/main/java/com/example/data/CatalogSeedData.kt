package com.example.data

object CatalogSeedData {
    data class SeedService(
        val id: String,
        val name: String,
        val category: String,
        val description: String,
        val features: List<String>,
        val requirements: List<String>,
        val priceLabel: String,
        val deliveryTime: String,
        val iconKey: String,
        val accentHex: String,
        val featured: Boolean,
        val sortOrder: Long,
    )

    data class SeedBanner(
        val id: String,
        val title: String,
        val subtitle: String,
        val badge: String,
        val imageKey: String,
        val actionUrl: String,
        val sortOrder: Long,
    )

    val initialServices = listOf(
        SeedService(
            id = "svc_telegram_bot",
            name = "Telegram Bot Development",
            category = "Bots & Automation",
            description = "High-throughput custom Telegram bots with inline menus, payment webhooks, role-based admin dashboards, and real-time analytics.",
            features = listOf("Webhook & polling engines", "Inline keyboards & mini-apps", "Admin broadcast panel", "Database & payment API sync"),
            requirements = listOf("BotFather token (post-confirmation)", "Workflow & commands outline", "Payment/API docs if applicable"),
            priceLabel = "From ₹4,999",
            deliveryTime = "3–7 days",
            iconKey = "telegram",
            accentHex = "#38BDF8",
            featured = true,
            sortOrder = 1
        ),
        SeedService(
            id = "svc_discord_bot",
            name = "Discord Bot Development",
            category = "Bots & Automation",
            description = "Scalable Discord bots featuring slash commands, ticket systems, moderation pipelines, leveling, and cross-server analytics.",
            features = listOf("Slash commands & modals", "Automated moderation & tickets", "Role sync & webhooks", "Cloud deployment setup"),
            requirements = listOf("Server workflow & role structure", "Moderation or ticket rules", "External API credentials later"),
            priceLabel = "From ₹4,499",
            deliveryTime = "3–6 days",
            iconKey = "discord",
            accentHex = "#818CF8",
            featured = true,
            sortOrder = 2
        ),
        SeedService(
            id = "svc_whatsapp_auto",
            name = "WhatsApp Automation",
            category = "Bots & Automation",
            description = "Official WhatsApp Business Cloud API automation for customer onboarding, order updates, smart auto-replies, and CRM integration.",
            features = listOf("Meta Cloud API compliant", "Template message workflows", "CRM & Google Sheets sync", "Multi-agent inbox routing"),
            requirements = listOf("Verified WhatsApp Business account", "Message templates & flow", "CRM endpoint or webhook"),
            priceLabel = "From ₹6,999",
            deliveryTime = "4–8 days",
            iconKey = "whatsapp",
            accentHex = "#10B981",
            featured = true,
            sortOrder = 3
        ),
        SeedService(
            id = "svc_website_dev",
            name = "Website Development",
            category = "Web & Mobile",
            description = "Responsive, high-converting web apps, SaaS landing pages, portals, and full-stack admin dashboards built with modern stacks.",
            features = listOf("Responsive dark/light UI", "SEO & fast Core Web Vitals", "CMS / Admin dashboard", "SSL & cloud hosting ready"),
            requirements = listOf("Brand colors & logo", "Page list & copy outline", "Reference websites if any"),
            priceLabel = "From ₹9,999",
            deliveryTime = "5–14 days",
            iconKey = "web",
            accentHex = "#22D3EE",
            featured = false,
            sortOrder = 4
        ),
        SeedService(
            id = "svc_android_app",
            name = "Android App Development",
            category = "Web & Mobile",
            description = "Native Kotlin & Jetpack Compose Android apps with Firebase backends, push notifications, clean MVVM architecture, and Play Store builds.",
            features = listOf("Jetpack Compose Material 3 UI", "Firebase Auth & Firestore sync", "Signed APK & AAB delivery", "Edge-to-edge adaptive layouts"),
            requirements = listOf("App feature list & flows", "Target backend preference", "Brand identity & icon brief"),
            priceLabel = "From ₹18,999",
            deliveryTime = "10–25 days",
            iconKey = "android",
            accentHex = "#34D399",
            featured = true,
            sortOrder = 5
        ),
        SeedService(
            id = "svc_custom_software",
            name = "Custom Software Development",
            category = "Systems & Engineering",
            description = "End-to-end tailored business software, internal ERP tools, billing engines, and desktop/cloud platforms engineered for reliability.",
            features = listOf("Modular clean architecture", "Role-based access control", "Automated reporting & exports", "Technical handoff docs"),
            requirements = listOf("Business process specification", "User roles & permissions", "Target OS or cloud stack"),
            priceLabel = "Custom Quote",
            deliveryTime = "2–5 weeks",
            iconKey = "software",
            accentHex = "#8B5CF6",
            featured = false,
            sortOrder = 6
        ),
        SeedService(
            id = "svc_api_integration",
            name = "API Integration",
            category = "Systems & Engineering",
            description = "Secure integration of payment gateways, SMS/email providers, logistics, CRM platforms, and lawful authorized third-party APIs.",
            features = listOf("REST, GraphQL & Webhooks", "Retry queues & rate limiting", "OAuth2 & token rotation", "Comprehensive test harness"),
            requirements = listOf("Official API documentation", "Sandbox access credentials", "Data mapping expectations"),
            priceLabel = "From ₹3,999",
            deliveryTime = "2–5 days",
            iconKey = "api",
            accentHex = "#F59E0B",
            featured = false,
            sortOrder = 7
        ),
        SeedService(
            id = "svc_python_dev",
            name = "Python Development",
            category = "Systems & Engineering",
            description = "Production Python backends (FastAPI/Django), ETL pipelines, data processing tools, CLI utilities, and scheduled cloud jobs.",
            features = listOf("Async FastAPI / Django APIs", "Dockerized deployments", "Structured logging & typing", "Unit test coverage"),
            requirements = listOf("Input/output data format", "Hosting environment details", "Performance targets"),
            priceLabel = "From ₹4,999",
            deliveryTime = "3–10 days",
            iconKey = "python",
            accentHex = "#60A5FA",
            featured = false,
            sortOrder = 8
        ),
        SeedService(
            id = "svc_automation_sys",
            name = "Automation Systems",
            category = "Bots & Automation",
            description = "Multi-step workflow automation linking forms, databases, spreadsheets, alerts, and operational dashboards without manual effort.",
            features = listOf("Scheduled & event triggers", "Error alerts & audit logs", "Cross-app webhook bridges", "Zero-downtime deployment"),
            requirements = listOf("Current manual workflow steps", "Apps/platforms to connect", "Alerting channel preference"),
            priceLabel = "From ₹5,499",
            deliveryTime = "3–7 days",
            iconKey = "automation",
            accentHex = "#A78BFA",
            featured = false,
            sortOrder = 9
        ),
        SeedService(
            id = "svc_ai_projects",
            name = "AI-Based Projects",
            category = "AI & Data",
            description = "Applied AI solutions including document summarizers, knowledge assistants, classification pipelines, and multimodal workflows.",
            features = listOf("Structured JSON extraction", "RAG & semantic search", "Evaluation & prompt guards", "Mobile/web UI integration"),
            requirements = listOf("Use-case goal & sample inputs", "Accuracy/latency requirements", "Preferred LLM provider"),
            priceLabel = "From ₹12,999",
            deliveryTime = "7–18 days",
            iconKey = "ai",
            accentHex = "#E879F9",
            featured = true,
            sortOrder = 10
        ),
        SeedService(
            id = "svc_database_dev",
            name = "Database Development",
            category = "AI & Data",
            description = "Schema design, Firestore security rules, PostgreSQL/MongoDB optimization, indexing strategies, and zero-loss migration scripts.",
            features = listOf("Normalized & NoSQL modeling", "Zero-trust security rules", "Backup & recovery scripts", "Query latency tuning"),
            requirements = listOf("Current schema or data size", "Access control rules", "Target database platform"),
            priceLabel = "From ₹5,999",
            deliveryTime = "3–8 days",
            iconKey = "database",
            accentHex = "#2DD4BF",
            featured = false,
            sortOrder = 11
        ),
        SeedService(
            id = "svc_custom_digital",
            name = "Custom Digital Solutions",
            category = "AI & Data",
            description = "Bespoke technical consulting, rapid MVP prototypes, architecture reviews, and lawful consent-based information integrations.",
            features = listOf("1-on-1 architecture scoping", "Security & privacy audit", "Rapid interactive MVP", "Post-launch maintenance plan"),
            requirements = listOf("Project vision summary", "Target launch timeline", "Budget range (optional)"),
            priceLabel = "Custom Quote",
            deliveryTime = "Flexible",
            iconKey = "spark",
            accentHex = "#FB7185",
            featured = false,
            sortOrder = 12
        ),
    )

    val initialBanners = listOf(
        SeedBanner(
            id = "banner_bots",
            title = "Next-Gen Bot Automation",
            subtitle = "Telegram, Discord & official WhatsApp Cloud API systems built for 24/7 scale.",
            badge = "FEATURED",
            imageKey = "bots",
            actionUrl = "",
            sortOrder = 1
        ),
        SeedBanner(
            id = "banner_apps",
            title = "Native Android & Web Suites",
            subtitle = "Production Kotlin Compose & full-stack dashboards with real-time cloud sync.",
            badge = "POPULAR",
            imageKey = "apps",
            actionUrl = "",
            sortOrder = 2
        ),
        SeedBanner(
            id = "banner_ai",
            title = "Applied AI Engineering",
            subtitle = "Document intelligence, smart workflows, and custom API integrations shipped fast.",
            badge = "NEW",
            imageKey = "ai",
            actionUrl = "",
            sortOrder = 3
        ),
    )
}
