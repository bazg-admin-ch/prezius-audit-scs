/**
 * Proxy config for redirecting relative API calls to the backend.
 *
 * @see https://github.com/chimurai/http-proxy-middleware#options
 */
module.exports = {
  "/prezius-audit/ui-api/*": {
    target: "http://localhost:8065",
    changeOrigin: true,
    secure: false,
    logLevel: "debug",
  },
};
