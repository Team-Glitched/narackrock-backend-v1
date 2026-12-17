# Sourced by deploy.sh on CT 102, under the deployment lock.
install -d -m 0755 "$dir/control"
if [ ! -f "$dir/broker.env" ]; then
    secret=$(openssl rand -hex 32)
    (umask 077
        printf '%s\n' 'RABBITMQ_DEFAULT_USER=narackrock' "RABBITMQ_DEFAULT_PASS=$secret" \
            'APP_CHAT_RELAY_HOST=narackrock-stomp' 'APP_CHAT_RELAY_LOGIN=narackrock' \
            "APP_CHAT_RELAY_PASSCODE=$secret" > "$dir/broker.env.new"
    )
    mv "$dir/broker.env.new" "$dir/broker.env"
    unset secret
fi
if ! docker container inspect narackrock-stomp >/dev/null 2>&1; then
    printf '%s\n' '[rabbitmq_stomp].' > "$dir/enabled_plugins"
    docker run --detach --restart unless-stopped --name narackrock-stomp \
        --hostname narackrock-stomp --network narackrock --env-file "$dir/broker.env" \
        --mount type=volume,src=narackrock-stomp-data,dst=/var/lib/rabbitmq \
        --mount "type=bind,src=$dir/enabled_plugins,dst=/etc/rabbitmq/enabled_plugins,readonly" \
        rabbitmq:4.1.8-alpine >/dev/null
elif [ "$(docker inspect --format '{{.State.Running}}' narackrock-stomp)" != true ]; then
    docker start narackrock-stomp >/dev/null
fi
for attempt in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20; do
    if docker exec narackrock-stomp rabbitmq-diagnostics -q check_port_listener 61613 >/dev/null 2>&1; then
        break
    fi
    if [ "$attempt" = 20 ]; then
        echo 'RabbitMQ did not start its STOMP listener' >&2
        exit 1
    fi
    sleep 3
done
