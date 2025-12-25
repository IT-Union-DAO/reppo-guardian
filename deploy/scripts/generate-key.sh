#!/bin/bash

# Script to generate a proper encryption key for settings
# This key is used to encrypt sensitive settings at rest in the database

echo "Generating a 32-byte base64-encoded encryption key for settings..."

# Generate a 32-byte (256-bit) random key and encode it in base64
ENCRYPTION_KEY=$(openssl rand -base64 32)

echo "Generated encryption key:"
echo "$ENCRYPTION_KEY"
echo
echo "Usage:"
echo "1. Copy this key to your SETTINGS_ENCRYPTION_KEY environment variable"
echo "2. In your .env file:"
echo "   SETTINGS_ENCRYPTION_KEY=$ENCRYPTION_KEY"
echo
echo "For Dokploy deployment:"
echo "- Set this value as a secret in the Dokploy environment variables"
echo "- Make sure it's marked as a secret for security"