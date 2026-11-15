# Google and Apple sign-in setup

The sign-in flow uses OpenID Connect authorization code callbacks handled by the API. Provider credentials stay on the server. The API validates provider ID tokens, maps the stable provider subject to a WalletApp user, then returns a short-lived one-time code in the frontend URL fragment. The frontend exchanges that code for its normal WalletApp session.

## Callback URLs

Register these exact HTTPS callback URLs with the providers:

- Google authorized redirect URI: `https://wallet-api-7dom.onrender.com/login/oauth2/code/google`
- Apple Return URL: `https://wallet-api-7dom.onrender.com/login/oauth2/code/apple`

For local development, set `WALLET_OAUTH_REDIRECT_BASE_URL=http://localhost:8080` and register the corresponding localhost callback for the provider being tested.

## Google

Create a Web application OAuth client in Google Cloud Console, configure its consent screen, and add the Google callback URL above as an authorized redirect URI. Set these secrets in the API hosting environment:

- `WALLET_GOOGLE_CLIENT_ID`
- `WALLET_GOOGLE_CLIENT_SECRET`

The API requests `openid`, `profile`, and `email`. Accounts are created or linked only when Google marks the email verified. Google account subject IDs are stored as the durable identity key.

## Apple

Sign in with Apple requires an Apple Developer account. Enable it for an App ID, create a Services ID for the web client, associate the API domain and exact Return URL above, and create a Sign in with Apple private key. Generate an Apple client-secret JWT for the Services ID and store these values in the API hosting environment:

- `WALLET_APPLE_CLIENT_ID` (the Services ID)
- `WALLET_APPLE_CLIENT_SECRET` (the generated client-secret JWT)

Apple client-secret JWTs expire and must be rotated before their expiry. Do not commit the `.p8` private key or the generated JWT. Apple may provide name details only on first consent; the API uses the verified email local part as a fallback name.

## Render

Set the four variables above in the `wallet-api` service's secret environment settings, and set `WALLET_OAUTH_REDIRECT_BASE_URL` to the API's actual public HTTPS origin. The Google and Apple buttons are enabled independently by `/api/v1/auth/providers` only when both credentials for that provider are present. Keep frontend callback URL in `WALLET_FRONTEND_BASE_URL`.
