## API Organization

### for all Extensions
- me.snoty.extension:extension-api
- me.snoty.extension:extension-plugin
  - depends on me.snoty.extension:extension-api

### for Node Extensions
- me.snoty.node:node-api
  - depends on me.snoty.extension:extension-api
  - depends on me.snoty.extension:extension-plugin
  - super thin, only things that require the plugin

### for Backend Extensions
- me.snoty.backend:backend-api
- me.snoty.backend:adapter-mongodb
- me.snoty.backend:adapter-sql
- me.snoty.backend:adapter-localauth-api
- me.snoty.backend:adapter-localauth
