#!/bin/bash

workspace=$1
information=$2

echo $workspace
echo $information

rm -rf ./vcms.tar

workDir=$workspace/artifacts

docker build --no-cache --rm -t vcms:${information} .
docker save -o vcms.tar vcms:${information}

if [ -d $workDir ]; then
  rm -rf $workDir
  mkdir -p $workDir
else mkdir $workDir; fi
cp -rf vcms.tar $workDir
