import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
export interface BlogSummary { id:number; title:string; slug:string; excerpt:string; publishedAt:string; hasFeaturedImage:boolean; }
export interface BlogPost extends BlogSummary { body:string; commentsEnabled:boolean; status?:string; createdAt?:string; updatedAt?:string; }
export interface BlogComment { id:number; postId:number; postTitle:string; authorName:string; body:string; status:string; createdAt:string; }
export interface PageResult<T> { content:T[]; totalPages:number; totalElements:number; number:number; }
@Injectable({providedIn:'root'}) export class BlogApiService {
 private readonly http=inject(HttpClient); private readonly base='/api/v1';
 list():Observable<PageResult<BlogSummary>>{return this.http.get<PageResult<BlogSummary>>(`${this.base}/blogs`)}
 get(slug:string):Observable<BlogPost>{return this.http.get<BlogPost>(`${this.base}/blogs/${encodeURIComponent(slug)}`)}
 comments(slug:string):Observable<PageResult<BlogComment>>{return this.http.get<PageResult<BlogComment>>(`${this.base}/blogs/${encodeURIComponent(slug)}/comments`)}
 comment(slug:string,body:string):Observable<BlogComment>{return this.http.post<BlogComment>(`${this.base}/blogs/${encodeURIComponent(slug)}/comments`,{body})}
 adminList():Observable<PageResult<BlogPost>>{return this.http.get<PageResult<BlogPost>>(`${this.base}/admin/blogs`)}
 adminGet(id:number):Observable<BlogPost>{return this.http.get<BlogPost>(`${this.base}/admin/blogs/${id}`)}
 save(post:Partial<BlogPost>,id?:number):Observable<BlogPost>{return id?this.http.put<BlogPost>(`${this.base}/admin/blogs/${id}`,post):this.http.post<BlogPost>(`${this.base}/admin/blogs`,post)}
 publish(id:number,yes:boolean):Observable<BlogPost>{return this.http.post<BlogPost>(`${this.base}/admin/blogs/${id}/${yes?'publish':'unpublish'}`,{})}
 commentsEnabled(id:number,enabled:boolean):Observable<BlogPost>{return this.http.patch<BlogPost>(`${this.base}/admin/blogs/${id}/comments`,{enabled})}
 upload(id:number,file:File):Observable<BlogPost>{const data=new FormData();data.append('image',file);return this.http.post<BlogPost>(`${this.base}/admin/blogs/${id}/image`,data)}
 pending():Observable<PageResult<BlogComment>>{return this.http.get<PageResult<BlogComment>>(`${this.base}/admin/blogs/comments/pending`)}
 review(id:number,yes:boolean):Observable<BlogComment>{return this.http.post<BlogComment>(`${this.base}/admin/blogs/comments/${id}/${yes?'approve':'reject'}`,{})}
}
