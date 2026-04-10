if (config.devServer) {
    config.devServer.proxy = [
        {
            context: ["/gateway/**"],
            target: 'http://localhost:8080',
            changeOrigin: true
        },
        {
            context: ["/rpc/*", "/rpcsse/*"],
            target: 'http://localhost:8080'
        },
        {
            context: ["/rpcws/*"],
            target: 'http://localhost:8080',
            ws: true
        },
        {
            context: ["/api/config/**"],
            target: 'http://localhost:7070',
            changeOrigin: true
        }
    ]
}
