package com.example.museo_de_los_museos_app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.example.museo_de_los_museos_app.ui.utils.urlImagenMuseo

/** Imagen del museo descargada de ms-museos con Coil (con caché: después de la primera vez se ve sin internet). */
@Composable
private fun ImagenMuseoBase(
    imagen: String,
    descripcion: String,
    modifier: Modifier,
    contentScale: ContentScale,
    tamanoIcono: Dp
) {
    val url = remember(imagen) { urlImagenMuseo(imagen) }
    if (url == null) {
        SinImagen(descripcion, modifier, tamanoIcono)
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = descripcion,
        contentScale = contentScale,
        modifier = modifier,
        loading = {
            Box(Modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(tamanoIcono / 2), strokeWidth = 2.dp)
            }
        },
        error = { SinImagen(descripcion, Modifier.fillMaxSize(), tamanoIcono) }
    )
}

/** Recuadro con el ícono de museo cuando no hay imagen o no se pudo descargar. */
@Composable
private fun SinImagen(descripcion: String, modifier: Modifier, tamanoIcono: Dp) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Museum,
            contentDescription = descripcion,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(tamanoIcono)
        )
    }
}

/** Imagen ancha del encabezado del detalle (alto fijo para que no salte mientras se descarga). */
@Composable
fun ImagenMuseoEncabezado(imagen: String, descripcion: String, modifier: Modifier = Modifier) {
    ImagenMuseoBase(
        imagen = imagen,
        descripcion = descripcion,
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Crop,
        tamanoIcono = 64.dp
    )
}

/** Miniatura cuadrada con bordes redondeados, para Favoritos y Resultado QR. */
@Composable
fun ImagenMuseoMiniatura(imagen: String, descripcion: String, modifier: Modifier = Modifier, tamano: Dp = 60.dp) {
    ImagenMuseoBase(
        imagen = imagen,
        descripcion = descripcion,
        modifier = modifier.size(tamano).clip(RoundedCornerShape(12.dp)),
        contentScale = ContentScale.Crop,
        tamanoIcono = tamano / 2
    )
}

/** Imagen ancha recortada con alto fijo, para tarjetas (Inicio). */
@Composable
fun ImagenMuseoBanner(imagen: String, descripcion: String, modifier: Modifier = Modifier, alto: Dp = 120.dp) {
    ImagenMuseoBase(
        imagen = imagen,
        descripcion = descripcion,
        modifier = modifier.fillMaxWidth().height(alto),
        contentScale = ContentScale.Crop,
        tamanoIcono = 40.dp
    )
}
