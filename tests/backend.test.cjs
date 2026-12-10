const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const s = fs.readFileSync(path.join(__dirname,'../backend/Code.gs'),'utf8');
const html = fs.readFileSync(path.join(__dirname,'../backend/Index.html'),'utf8');
let props = {}, flushFails = false, released = 0, active = 'owner@example.test';
const mock = {
  PropertiesService:{getScriptProperties:()=>({getProperty:k=>props[k]||null})},
  Session:{getActiveUser:()=>({getEmail:()=>active}),getEffectiveUser:()=>({getEmail:()=> 'owner@example.test'})},
  LockService:{getScriptLock:()=>({tryLock:()=>true,releaseLock:()=>released++})},
  SpreadsheetApp:{flush:()=>{if(flushFails)throw Error('permission denied')}},
  Utilities:{getUuid:()=> '12345678-1234-1234-1234-123456789abc'},
  console:{log:()=>{}}
};
const api = new Function(...Object.keys(mock),s+'\nreturn {candidate_,requireConfig_,assertSubmitter_,parseLinkedInPostHtml_,withLock_,diagnoseLinkedInLinks,diagnoseHistoryWrite}')( ...Object.values(mock));
let count=0;
function check(name,fn){fn();count++;console.log('PASS '+name);}
check('HTML script parses',()=>new Function(html.match(/<script>([\s\S]*?)<\/script>/)[1]));
check('No default applicant',()=>assert.throws(()=>api.candidate_(),/CANDIDATE_NAME/));
check('Missing identity blocks application',()=>assert.throws(()=>api.requireConfig_(),/CANDIDATE_NAME/));
props={CANDIDATE_NAME:'Sample Applicant',CANDIDATE_LINKEDIN_URL:'https://www.linkedin.com/in/sample-applicant'};
check('Identity configured',()=>assert.deepEqual(api.candidate_(),{name:'Sample Applicant',linkedin:'https://www.linkedin.com/in/sample-applicant'}));
props.CANDIDATE_LINKEDIN_URL='https://linkedin.com.evil.example/in/sample';
check('Invalid profile rejected',()=>assert.throws(()=>api.candidate_(),/CANDIDATE_LINKEDIN_URL/));
props.CANDIDATE_LINKEDIN_URL='https://linkedin.com/in/sample';
props.CANDIDATE_NAME='Sample\nApplicant';
check('Header injection rejected',()=>assert.throws(()=>api.candidate_(),/CANDIDATE_NAME/));
props.CANDIDATE_NAME='Sample Applicant';
check('Unconfigured diagnostics do not fetch',()=>api.diagnoseLinkedInLinks());
check('Native owner recognized',()=>assert.equal(api.assertSubmitter_().role,'owner'));
active='other@example.test';
check('Unauthorized account rejected',()=>assert.throws(()=>api.assertSubmitter_(),/not authorized/));
check('Unauthorized diagnostic rejected',()=>assert.equal(api.diagnoseHistoryWrite().code,'FORBIDDEN'));
active='owner@example.test';
check('Normal lock succeeds',()=>assert.equal(api.withLock_(()=>42),42));
flushFails=true;
check('Flush error fails closed',()=>assert.throws(()=>api.withLock_(()=>42),/permission denied/));
check('Lock always released',()=>assert.equal(released,2));
const ms=1796900000000;
const id=String(BigInt(ms)*4194304n), id2=String(BigInt(ms+200)*4194304n);
const req='https://www.linkedin.com/posts/sample-hiring-share-'+id+'-abcd/';
const can='https://www.linkedin.com/posts/example-company_sample-hiring-activity-'+id2+'-efgh';
const body='We are hiring a Sample Analyst. This synthetic fixture contains a long enough job description for testing public post extraction, and a fictional application address: hiring@example.com.';
const node={'@type':'SocialMediaPosting','@id':can,datePublished:new Date(ms+100).toISOString(),articleBody:body,author:{url:'https://www.linkedin.com/company/example-company','@type':'Organization'}};
function page(n=node,og=can,desc=body){return '<html><head><link rel="canonical" href="'+can+'"><meta property="og:url" content="'+og+'"><meta name="description" content="'+desc+'"><meta property="og:description" content="'+desc+'"></head><body><script type="application/ld+json">'+JSON.stringify(n)+'</script></body></html>';}
check('Authorless alias corroboration',()=>assert.equal(api.parseLinkedInPostHtml_(page(),req).job.description,body));
check('Wrong topic rejected',()=>assert.equal(api.parseLinkedInPostHtml_(page(),req.replace('sample-hiring','unrelated')).ok,false));
check('Wrong author rejected',()=>assert.equal(api.parseLinkedInPostHtml_(page({...node,author:{url:'https://www.linkedin.com/company/other'}}),req).ok,false));
check('Conflicting canonical tags rejected',()=>assert.equal(api.parseLinkedInPostHtml_(page(node,can.replace(id2,id)),req).ok,false));
check('Wrong publication time rejected',()=>assert.equal(api.parseLinkedInPostHtml_(page({...node,datePublished:new Date(ms+60000).toISOString()}),req).ok,false));
check('Same canonical extracts',()=>assert.equal(api.parseLinkedInPostHtml_(page(),can).ok,true));
console.log(count+' backend checks passed. No network or email.');
