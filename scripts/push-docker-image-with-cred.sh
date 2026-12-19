#!/bin/bash

docker build \
  --build-arg GPR_USER="${GPR_USER:?Set GPR_USER}" \
  --build-arg GPR_KEY="${GPR_KEY:?Set GPR_KEY}" \
  -t danilchet/profile-ms:mark .