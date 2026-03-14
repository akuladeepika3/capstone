# Demo CLI Guide

This CLI lets you create customers, log them in, add products, and place orders from a simple console prompt instead of manually writing `curl` commands.

## Start the application first

```bash
cd /Users/saisasikiranminnakuru/deepika/scalify-commerce
mvn clean package
docker compose up --build -d
```

## Start the demo CLI

```bash
chmod +x scripts/demo-cli.sh
./scripts/demo-cli.sh
```

You will then get a prompt like:

```text
demo>
```

## Supported commands

```text
create admin
login admin
create customer1
login customer1
create customer2
login customer2
add product SKU-1001 "Mechanical Keyboard" 5499 10 Accessories "Wireless keyboard"
add product SKU-1002 "Wireless Mouse" 1499 25 Accessories "Bluetooth mouse"
list products
place order customer1 1:1
place order customer2 1:1 2:2
get order 1 customer1
get payment 1 customer1
list notifications customer1
get me customer1
show token admin
show token customer1
exit
```

The web UI is separate from this CLI and is available at:

```text
http://localhost:8080/app
```

## Customer naming convention

The CLI maps customer names automatically:

- `customer1` -> `buyer1@scalify.com`
- `customer2` -> `buyer2@scalify.com`
- `customer3` -> `buyer3@scalify.com`

So when you run:

```text
create customer1
```

it registers:

```text
buyer1@scalify.com
```

## Example flow for multiple customers

```text
create admin
login admin
create customer1
login customer1
create customer2
login customer2
add product SKU-1001 "Mechanical Keyboard" 5499 10 Accessories "Wireless keyboard"
add product SKU-1002 "Wireless Mouse" 1499 25 Accessories "Bluetooth mouse"
list products
place order customer1 1:1
place order customer2 1:1 2:2
list notifications customer1
list notifications customer2
```

## One-shot command mode

You can also run one command directly without entering prompt mode:

```bash
./scripts/demo-cli.sh create customer1
./scripts/demo-cli.sh login customer1
./scripts/demo-cli.sh list products
./scripts/demo-cli.sh show token customer1
```

## State storage

The CLI stores tokens and a few last-used values under:

```text
.demo-state/
```

This is how it remembers logged-in admin and customers between commands.

## Fetching tokens from the prompt

After login, you can print the saved token directly from the CLI:

```text
show token admin
show token customer1
show token customer2
```

Example:

```text
login customer1
show token customer1
```

## Notes

- `add product ...` requires `login admin` first.
- `place order customerN ...` requires `login customerN` first.
- product ids used in `place order` come from `list products`.
- product search is available through the UI or the `/api/products?q=...` endpoint.
- inventory management is available through the UI and `/api/inventory`.
- notifications can be viewed both through CLI and in MailHog at `http://localhost:8025`.
