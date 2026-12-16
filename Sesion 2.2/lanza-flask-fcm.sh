docker run --name amigos \
  -e DEPLOYMENT_MODE=production \
  -e PYTHONUNBUFFERED=1 \
  -e DATABASE_URI=mysql+pymysql://amigosuser:amigospass@basedatos/amigosdb \
  --rm -d --network pruebas ing_serv_amigos_fcm